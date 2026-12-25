import json
import os
import time
import urllib.error
import urllib.request


connect_url = os.environ["CONNECT_URL"].rstrip("/")
connector_name = "inventory-products-cdc"
connector_url = f"{connect_url}/connectors/{connector_name}"
config = {
    "connector.class": "io.debezium.connector.postgresql.PostgresConnector",
    "database.hostname": "inventory-postgres",
    "database.port": "5432",
    "database.user": os.environ["INVENTORY_CDC_DB_USER"],
    "database.password": os.environ["INVENTORY_CDC_DB_PASSWORD"],
    "database.dbname": "ecommerce_inventory",
    "topic.prefix": "ecommerce.inventory",
    "plugin.name": "pgoutput",
    "slot.name": "inventory_products_cdc",
    "publication.name": "inventory_products_publication",
    "publication.autocreate.mode": "filtered",
    "table.include.list": "public.inventory_products",
    "snapshot.mode": "initial",
    "decimal.handling.mode": "string",
    "tombstones.on.delete": "false",
}

request = urllib.request.Request(
    f"{connector_url}/config",
    data=json.dumps(config).encode("utf-8"),
    headers={"Content-Type": "application/json"},
    method="PUT",
)
with urllib.request.urlopen(request, timeout=20) as response:
    print(f"Applied Debezium connector configuration (HTTP {response.status}).", flush=True)

deadline = time.monotonic() + 180
while time.monotonic() < deadline:
    status_request = urllib.request.Request(f"{connector_url}/status")
    try:
        with urllib.request.urlopen(status_request, timeout=10) as response:
            status = json.load(response)
    except urllib.error.HTTPError as error:
        if error.code != 404:
            raise
        time.sleep(2)
        continue

    connector_state = status.get("connector", {}).get("state")
    task_states = [task.get("state") for task in status.get("tasks", [])]
    if connector_state == "FAILED" or "FAILED" in task_states:
        raise RuntimeError(
            f"Debezium connector failed (connector={connector_state}, tasks={task_states}); "
            "inspect the debezium-connect logs for the task error."
        )
    if connector_state == "RUNNING" and task_states and all(state == "RUNNING" for state in task_states):
        print(f"Debezium connector {connector_name} is RUNNING.", flush=True)
        break
    time.sleep(2)
else:
    raise TimeoutError(f"Debezium connector {connector_name} did not become RUNNING within 180 seconds.")
