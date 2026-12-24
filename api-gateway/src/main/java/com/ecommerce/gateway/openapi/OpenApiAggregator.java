package com.ecommerce.gateway.openapi;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

/**
 * Combines service OpenAPI documents without allowing one service's component
 * names or operation identifiers to shadow another's.
 */
@Component
public class OpenApiAggregator {

	private static final Set<String> HTTP_METHODS = Set.of(
			"get", "put", "post", "delete", "options", "head", "patch", "trace");

	private final ObjectMapper objectMapper;

	public OpenApiAggregator(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	public ObjectNode aggregate(List<ServiceSpec> serviceSpecs) {
		ObjectNode result = objectMapper.createObjectNode();
		result.put("openapi", "3.0.1");
		result.set("info", objectMapper.createObjectNode()
				.put("title", "E-commerce API Catalog")
				.put("version", "1.0.0")
				.put("description", "Combined API specifications. Operations are grouped by owning service."));
		result.set("paths", objectMapper.createObjectNode());
		result.set("components", objectMapper.createObjectNode());
		result.set("tags", objectMapper.createArrayNode());

		ObjectNode paths = (ObjectNode) result.get("paths");
		ObjectNode components = (ObjectNode) result.get("components");
		ArrayNode tags = (ArrayNode) result.get("tags");
		ObjectNode serviceInfo = objectMapper.createObjectNode();
		ObjectNode serviceServers = objectMapper.createObjectNode();
		ObjectNode serviceTags = objectMapper.createObjectNode();
		ObjectNode serviceExternalDocs = objectMapper.createObjectNode();

		for (ServiceSpec service : serviceSpecs) {
			ObjectNode document = service.document().deepCopy();
			applyGlobalSecurity(document);
			String prefix = service.id() + "__";
			renameComponents(document, prefix);
			rewriteReferences(document, prefix);
			rewriteSecurityRequirements(document, prefix);
			copyComponents(document, components);
			preserveServiceMetadata(
					document, service, serviceInfo, serviceServers, serviceTags, serviceExternalDocs);
			mergeServiceTags(tags, service, document);
			mergeServicePaths(paths, document.path("paths"), service);
		}

		result.set("tags", retainUsedTags(tags, paths));
		result.set("x-service-info", serviceInfo);
		result.set("x-service-servers", serviceServers);
		result.set("x-service-tags", serviceTags);
		result.set("x-service-external-docs", serviceExternalDocs);
		return result;
	}

	private ArrayNode retainUsedTags(ArrayNode declaredTags, ObjectNode paths) {
		Set<String> usedTags = new LinkedHashSet<>();
		paths.properties().forEach(pathEntry -> {
			if (!(pathEntry.getValue() instanceof ObjectNode pathItem)) {
				return;
			}
			pathItem.properties().forEach(methodEntry -> {
				if (!HTTP_METHODS.contains(methodEntry.getKey().toLowerCase())
						|| !(methodEntry.getValue() instanceof ObjectNode operation)) {
					return;
				}
				JsonNode operationTags = operation.get("tags");
				if (operationTags instanceof ArrayNode tagArray) {
					tagArray.forEach(tag -> {
						if (tag.isTextual()) {
							usedTags.add(tag.textValue());
						}
					});
				}
			});
		});

		ArrayNode retainedTags = objectMapper.createArrayNode();
		Set<String> declaredNames = new HashSet<>();
		declaredTags.forEach(tag -> {
			JsonNode name = tag.path("name");
			if (name.isTextual() && usedTags.contains(name.textValue()) && declaredNames.add(name.textValue())) {
				retainedTags.add(tag);
			}
		});
		usedTags.stream()
				.filter(name -> !declaredNames.contains(name))
				.forEach(name -> retainedTags.add(objectMapper.createObjectNode()
						.put("name", name)
						.put("description", "Operations provided by " + name + ".")));
		return retainedTags;
	}

	private void applyGlobalSecurity(ObjectNode document) {
		JsonNode defaultSecurity = document.get("security");
		JsonNode pathsNode = document.path("paths");
		if (defaultSecurity == null || !(pathsNode instanceof ObjectNode paths)) {
			return;
		}
		paths.properties().forEach(pathEntry -> {
			if (!(pathEntry.getValue() instanceof ObjectNode pathItem)) {
				return;
			}
			pathItem.properties().forEach(methodEntry -> {
				if (HTTP_METHODS.contains(methodEntry.getKey().toLowerCase())
						&& methodEntry.getValue() instanceof ObjectNode operation
						&& !operation.has("security")) {
					operation.set("security", defaultSecurity.deepCopy());
				}
			});
		});
	}

	private void renameComponents(ObjectNode document, String prefix) {
		JsonNode componentsNode = document.path("components");
		if (!(componentsNode instanceof ObjectNode componentObject)) {
			return;
		}
		Iterator<Map.Entry<String, JsonNode>> groups = componentObject.properties().iterator();
		while (groups.hasNext()) {
			JsonNode groupNode = groups.next().getValue();
			if (!(groupNode instanceof ObjectNode group)) {
				continue;
			}
			ObjectNode renamed = objectMapper.createObjectNode();
			group.properties().forEach(entry -> renamed.set(prefix + entry.getKey(), entry.getValue()));
			replaceObjectContents(group, renamed);
		}
	}

	private void rewriteReferences(JsonNode node, String prefix) {
		if (node instanceof ObjectNode object) {
			JsonNode ref = object.get("$ref");
			if (ref != null && ref.isTextual()) {
				object.put("$ref", qualifyComponentReference(ref.textValue(), prefix));
			}
			object.properties().forEach(entry -> rewriteReferences(entry.getValue(), prefix));
		} else if (node instanceof ArrayNode array) {
			array.forEach(child -> rewriteReferences(child, prefix));
		}
	}

	private String qualifyComponentReference(String reference, String prefix) {
		String marker = "#/components/";
		if (!reference.startsWith(marker)) {
			return reference;
		}
		String remainder = reference.substring(marker.length());
		int separator = remainder.indexOf('/');
		if (separator < 0 || separator == remainder.length() - 1) {
			return reference;
		}
		String group = remainder.substring(0, separator);
		String encodedName = remainder.substring(separator + 1);
		int nextSeparator = encodedName.indexOf('/');
		String name = nextSeparator < 0 ? encodedName : encodedName.substring(0, nextSeparator);
		String suffix = nextSeparator < 0 ? "" : encodedName.substring(nextSeparator);
		return marker + group + "/" + escapePointerToken(prefix + unescapePointerToken(name)) + suffix;
	}

	private void rewriteSecurityRequirements(JsonNode node, String prefix) {
		if (node instanceof ObjectNode object) {
			JsonNode security = object.get("security");
			if (security instanceof ArrayNode requirements) {
				for (JsonNode requirementNode : requirements) {
					if (requirementNode instanceof ObjectNode requirement) {
						ObjectNode renamed = objectMapper.createObjectNode();
						requirement.properties().forEach(entry ->
								renamed.set(prefix + entry.getKey(), entry.getValue()));
						replaceObjectContents(requirement, renamed);
					}
				}
			}
			object.properties().forEach(entry -> rewriteSecurityRequirements(entry.getValue(), prefix));
		} else if (node instanceof ArrayNode array) {
			array.forEach(child -> rewriteSecurityRequirements(child, prefix));
		}
	}

	private void copyComponents(ObjectNode document, ObjectNode aggregateComponents) {
		JsonNode source = document.path("components");
		if (!(source instanceof ObjectNode sourceComponents)) {
			return;
		}
		sourceComponents.properties().forEach(groupEntry -> {
			if (!(groupEntry.getValue() instanceof ObjectNode sourceGroup)) {
				return;
			}
			JsonNode current = aggregateComponents.get(groupEntry.getKey());
			ObjectNode targetGroup;
			if (current instanceof ObjectNode objectGroup) {
				targetGroup = objectGroup;
			} else {
				targetGroup = objectMapper.createObjectNode();
				aggregateComponents.set(groupEntry.getKey(), targetGroup);
			}
			sourceGroup.properties().forEach(entry -> targetGroup.set(entry.getKey(), entry.getValue()));
		});
	}

	private void preserveServiceMetadata(
			ObjectNode document,
			ServiceSpec service,
			ObjectNode serviceInfo,
			ObjectNode serviceServers,
			ObjectNode serviceTags,
			ObjectNode serviceExternalDocs) {
		JsonNode info = document.get("info");
		if (info != null) {
			serviceInfo.set(service.id(), info);
		}
		JsonNode servers = document.get("servers");
		if (servers != null) {
			serviceServers.set(service.id(), servers);
		}
		JsonNode tags = document.get("tags");
		if (tags != null) {
			serviceTags.set(service.id(), tags);
		}
		JsonNode externalDocs = document.get("externalDocs");
		if (externalDocs != null) {
			serviceExternalDocs.set(service.id(), externalDocs);
		}
	}

	private void mergeServiceTags(ArrayNode aggregateTags, ServiceSpec service, ObjectNode document) {
		JsonNode sourceTags = document.path("tags");
		if (sourceTags instanceof ArrayNode tags && !tags.isEmpty()) {
			tags.forEach(sourceTag -> {
				if (!(sourceTag instanceof ObjectNode tagObject) || !sourceTag.path("name").isTextual()) {
					return;
				}
				ObjectNode groupedTag = tagObject.deepCopy();
				groupedTag.put("name", service.displayName() + " / " + sourceTag.path("name").textValue());
				aggregateTags.add(groupedTag);
			});
			return;
		}
		aggregateTags.add(objectMapper.createObjectNode()
				.put("name", service.displayName())
				.put("description", "Operations provided by " + service.displayName() + "."));
	}

	private void mergeServicePaths(ObjectNode aggregatePaths, JsonNode sourcePaths, ServiceSpec service) {
		if (!(sourcePaths instanceof ObjectNode paths)) {
			return;
		}
		paths.properties().forEach(pathEntry -> {
			String path = pathEntry.getKey();
			if (!(pathEntry.getValue() instanceof ObjectNode pathItem)) {
				return;
			}
			pathItem.properties().forEach(methodEntry -> {
				String method = methodEntry.getKey();
				if (!HTTP_METHODS.contains(method.toLowerCase())) {
					return;
				}
				if (!(methodEntry.getValue() instanceof ObjectNode sourceOperation)) {
					return;
				}
				ObjectNode operation = sourceOperation.deepCopy();
				mergePathItemMetadata(operation, pathItem);
				addServiceOperationMetadata(operation, service);

				String destinationPath = path;
				ObjectNode targetPath = pathItem(aggregatePaths, destinationPath);
				if (targetPath.has(method)) {
					destinationPath = duplicatePath(aggregatePaths, path, service.id());
					targetPath = pathItem(aggregatePaths, destinationPath);
					operation.put("x-original-path", path);
					String description = operation.path("description").asText();
					operation.put("description", description
							+ (description.isBlank() ? "" : "\n\n")
							+ "Catalog alias for a duplicate path/method. The service endpoint's original path is `"
							+ path + "`; see `x-service-id` and `x-original-path`.");
				}
				targetPath.set(method, operation);
				targetPath.put("x-service-id", service.id());
				targetPath.put("x-service-name", service.displayName());
			});
		});
	}

	private void mergePathItemMetadata(ObjectNode operation, ObjectNode pathItem) {
		LinkedHashMap<String, JsonNode> parameters = new LinkedHashMap<>();
		addParameters(parameters, pathItem.get("parameters"));
		addParameters(parameters, operation.get("parameters"));
		if (!parameters.isEmpty()) {
			ArrayNode combined = objectMapper.createArrayNode();
			parameters.values().forEach(combined::add);
			operation.set("parameters", combined);
		}

		ObjectNode metadata = objectMapper.createObjectNode();
		pathItem.properties().forEach(entry -> {
			if (!"parameters".equals(entry.getKey()) && !HTTP_METHODS.contains(entry.getKey().toLowerCase())) {
				metadata.set(entry.getKey(), entry.getValue().deepCopy());
			}
		});
		if (!metadata.isEmpty()) {
			operation.set("x-service-path-item-metadata", metadata);
		}
	}

	private void addParameters(LinkedHashMap<String, JsonNode> target, JsonNode source) {
		if (!(source instanceof ArrayNode parameters)) {
			return;
		}
		parameters.forEach(parameter -> {
			String identity;
			if (parameter.has("$ref")) {
				identity = "$ref:" + parameter.path("$ref").asText();
			} else {
				identity = parameter.path("name").asText() + ":" + parameter.path("in").asText();
			}
			target.put(identity, parameter.deepCopy());
		});
	}

	private ObjectNode pathItem(ObjectNode paths, String path) {
		JsonNode existing = paths.get(path);
		if (existing instanceof ObjectNode item) {
			return item;
		}
		ObjectNode item = objectMapper.createObjectNode();
		paths.set(path, item);
		return item;
	}

	private void addServiceOperationMetadata(ObjectNode operation, ServiceSpec service) {
		operation.put("x-service-id", service.id());
		operation.put("x-service-name", service.displayName());
		JsonNode operationId = operation.get("operationId");
		if (operationId != null && operationId.isTextual()) {
			operation.put("operationId", service.id() + "__" + operationId.textValue());
		}

		JsonNode sourceTags = operation.get("tags");
		List<String> originalTags = new ArrayList<>();
		if (sourceTags instanceof ArrayNode tagArray) {
			tagArray.forEach(tag -> {
				if (tag.isTextual()) {
					originalTags.add(tag.textValue());
				}
			});
		}
		ArrayNode groupedTags = objectMapper.createArrayNode();
		if (originalTags.isEmpty()) {
			groupedTags.add(service.displayName());
		} else {
			for (String originalTag : originalTags) {
				String groupedTag = service.displayName() + " / " + originalTag;
				groupedTags.add(groupedTag);
			}
		}
		operation.set("tags", groupedTags);
	}

	private String duplicatePath(ObjectNode paths, String originalPath, String serviceId) {
		String prefix = "/__services/" + serviceId;
		String candidate = prefix + (originalPath.startsWith("/") ? originalPath : "/" + originalPath);
		int suffix = 2;
		while (paths.has(candidate)) {
			candidate = prefix + "-" + suffix++
					+ (originalPath.startsWith("/") ? originalPath : "/" + originalPath);
		}
		return candidate;
	}

	private String unescapePointerToken(String token) {
		return token.replace("~1", "/").replace("~0", "~");
	}

	private String escapePointerToken(String token) {
		return token.replace("~", "~0").replace("/", "~1");
	}

	private void replaceObjectContents(ObjectNode target, ObjectNode replacement) {
		List<String> existingFields = new ArrayList<>();
		target.propertyNames().forEach(existingFields::add);
		existingFields.forEach(target::remove);
		replacement.properties().forEach(entry -> target.set(entry.getKey(), entry.getValue()));
	}

	public record ServiceSpec(String id, String displayName, ObjectNode document) {
		public ServiceSpec {
			if (id == null || !id.matches("[a-z0-9-]+")) {
				throw new IllegalArgumentException("Service ID must be lowercase alphanumeric with hyphens");
			}
			if (displayName == null || displayName.isBlank() || document == null) {
				throw new IllegalArgumentException("Service name and OpenAPI document are required");
			}
		}
	}
}
