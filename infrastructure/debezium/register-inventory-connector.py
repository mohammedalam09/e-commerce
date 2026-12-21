import json
import os
import time
import urllib.error
import urllib.request


connect_url = os.environ.get("CONNECT_URL", "http://debezium-connect:8083")
connector_name = "inventory-products-cdc"
configuration = {
    "connector.class": "io.debezium.connector.postgresql.PostgresConnector",
    "database.hostname": "inventory-service-db",
    "database.port": "5432",
    "database.user": os.environ["INVENTORY_DB_USERNAME"],
    "database.password": os.environ["INVENTORY_DB_PASSWORD"],
    "database.dbname": os.environ["INVENTORY_DB_NAME"],
    "topic.prefix": "ecommerce.inventory",
    "schema.include.list": "public",
    "table.include.list": "public.inventory_products",
    "column.exclude.list": (
        "public.inventory_products.name,"
        "public.inventory_products.description,"
        "public.inventory_products.reserved_quantity,"
        "public.inventory_products.version"
    ),
    "plugin.name": "pgoutput",
    "slot.name": "ecommerce_inventory_products",
    "publication.name": "ecommerce_inventory_products",
    "publication.autocreate.mode": "filtered",
    "snapshot.mode": "initial",
    "decimal.handling.mode": "string",
    "tombstones.on.delete": "false",
    "slot.drop.on.stop": "false",
}

request_data = json.dumps(configuration).encode("utf-8")
request = urllib.request.Request(
    f"{connect_url}/connectors/{connector_name}/config",
    data=request_data,
    headers={"Content-Type": "application/json"},
    method="PUT",
)

while True:
    try:
        with urllib.request.urlopen(request, timeout=5) as response:
            print(f"Registered {connector_name}: HTTP {response.status}", flush=True)
            break
    except urllib.error.HTTPError as error:
        if error.code not in (404, 409) and error.code < 500:
            raise
        print(f"Connect API returned HTTP {error.code}; retrying", flush=True)
        time.sleep(5)
    except (urllib.error.URLError, TimeoutError):
        print("Waiting for Kafka Connect REST API", flush=True)
        time.sleep(5)
