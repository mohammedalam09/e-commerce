package com.ecommerce.user;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.isEmptyOrNullString;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

import com.ecommerce.user.repository.UserRepository;
import com.ecommerce.user.service.TokenRevocationStore;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Import(UserApiIntegrationTests.RevocationTestConfiguration.class)
class UserApiIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private InMemoryTokenRevocationStore revocationStore;

	@Autowired
	private JwtDecoder jwtDecoder;

	@BeforeEach
	void clearUsers() {
		userRepository.deleteAll();
		revocationStore.clear();
	}

	@Test
	void registerLoginAndReadAuthenticatedProfile() throws Exception {
		String registrationRequest = """
				{
				  "email": "buyer@example.com",
				  "password": "secure-password-123",
				  "firstName": "Taylor",
				  "lastName": "Buyer"
				}
				""";

		MvcResult registration = mockMvc.perform(post("/api/auth/signup")
						.contentType(MediaType.APPLICATION_JSON)
						.content(registrationRequest))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.accessToken", not(isEmptyOrNullString())))
				.andExpect(jsonPath("$.tokenType").doesNotExist())
				.andExpect(jsonPath("$.expiresIn").doesNotExist())
				.andReturn();

		String registrationToken = JsonPath.read(
				registration.getResponse().getContentAsString(), "$.accessToken");
		var user = userRepository.findByEmail("buyer@example.com").orElseThrow();
		var jwt = jwtDecoder.decode(registrationToken);
		assertEquals(user.getId().toString(), jwt.getSubject());
		assertEquals("buyer@example.com", jwt.getClaimAsString("email"));
		assertEquals(900, jwt.getExpiresAt().getEpochSecond() - jwt.getIssuedAt().getEpochSecond());

		mockMvc.perform(authenticated(get("/api/users"), registrationToken, "buyer@example.com"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("buyer@example.com"))
				.andExpect(jsonPath("$.firstName").value("Taylor"))
				.andExpect(jsonPath("$.role").value("USER"))
				.andExpect(jsonPath("$.password").doesNotExist());

		mockMvc.perform(get("/api/users")
						.header("Authorization", "Bearer " + registrationToken)
						.header("X-User-Id", "00000000-0000-0000-0000-000000000001"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(authenticated(get("/api/users/me"), registrationToken, "buyer@example.com"))
				.andExpect(status().isNotFound());

		String loginRequest = """
				{
				  "email": "BUYER@example.com",
				  "password": "secure-password-123"
				}
				""";
		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginRequest))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken", not(isEmptyOrNullString())));
	}

	@Test
	void logoutRevokesTokenAndDeleteRemovesCurrentUser() throws Exception {
		String signupRequest = """
				{
				  "email": "delete@example.com",
				  "password": "secure-password-123",
				  "firstName": "Delete",
				  "lastName": "Me"
				}
				""";
		MvcResult signup = mockMvc.perform(post("/api/auth/signup")
						.contentType(MediaType.APPLICATION_JSON)
						.content(signupRequest))
				.andExpect(status().isCreated())
				.andReturn();
		String token = JsonPath.read(signup.getResponse().getContentAsString(), "$.accessToken");

		mockMvc.perform(authenticated(post("/api/auth/logout"), token, "delete@example.com"))
				.andExpect(status().isNoContent());
		mockMvc.perform(authenticated(get("/api/users"), token, "delete@example.com"))
				.andExpect(status().isUnauthorized());

		MvcResult anotherSignup = mockMvc.perform(post("/api/auth/signup")
						.contentType(MediaType.APPLICATION_JSON)
						.content(signupRequest.replace("delete@example.com", "remove@example.com")))
				.andExpect(status().isCreated())
				.andReturn();
		String anotherToken = JsonPath.read(
				anotherSignup.getResponse().getContentAsString(), "$.accessToken");
		String anotherUserId = userRepository.findByEmail("remove@example.com")
				.orElseThrow()
				.getId()
				.toString();

		mockMvc.perform(authenticated(delete("/api/users"), anotherToken, "remove@example.com"))
				.andExpect(status().isNoContent());
		assertFalse(userRepository.existsByEmail("remove@example.com"));
		mockMvc.perform(authenticatedWithId(get("/api/users"), anotherToken, anotherUserId))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void addressApisAreScopedToTheAuthenticatedUserAndSupportCrud() throws Exception {
		String ownerToken = createUserAndGetToken("address-owner@example.com");
		String otherUserToken = createUserAndGetToken("address-other@example.com");
		String homeAddress = """
				{
				  "label": "Home",
				  "recipientName": "Taylor Buyer",
				  "phoneNumber": "+1-555-0100",
				  "addressLine1": "123 Main Street",
				  "addressLine2": "Apt 4",
				  "city": "Springfield",
				  "stateProvince": "IL",
				  "postalCode": "62701",
				  "country": "United States",
				  "defaultAddress": true
				}
				""";

		MvcResult created = mockMvc.perform(authenticated(post("/api/user/address"), ownerToken, "address-owner@example.com")
						.contentType(MediaType.APPLICATION_JSON)
						.content(homeAddress))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.label").value("Home"))
				.andExpect(jsonPath("$.defaultAddress").value(true))
				.andReturn();
		String homeAddressId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

		mockMvc.perform(authenticated(get("/api/user/address"), ownerToken, "address-owner@example.com"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].addressLine1").value("123 Main Street"));

		mockMvc.perform(authenticated(get("/api/user/address"), otherUserToken, "address-other@example.com"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));

		mockMvc.perform(authenticated(patch("/api/user/address/{addressId}", homeAddressId),
						otherUserToken, "address-other@example.com")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"label":"Unauthorized edit"}
								"""))
				.andExpect(status().isNotFound());

		String officeAddress = homeAddress
				.replace("\"Home\"", "\"Office\"")
				.replace("\"123 Main Street\"", "\"500 Market Street\"")
				.replace("\"Apt 4\"", "null");
		MvcResult secondAddress = mockMvc.perform(authenticated(post("/api/user/address"),
						ownerToken, "address-owner@example.com")
						.contentType(MediaType.APPLICATION_JSON)
						.content(officeAddress))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.defaultAddress").value(true))
				.andReturn();
		String officeAddressId = JsonPath.read(
				secondAddress.getResponse().getContentAsString(), "$.id");

		mockMvc.perform(authenticated(patch("/api/user/address/{addressId}", homeAddressId),
						ownerToken, "address-owner@example.com")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"label":"Primary Home","phoneNumber":"+1-555-0199","addressLine2":""}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.label").value("Primary Home"))
				.andExpect(jsonPath("$.phoneNumber").value("+1-555-0199"))
				.andExpect(jsonPath("$.addressLine1").value("123 Main Street"))
				.andExpect(jsonPath("$.addressLine2").doesNotExist())
				.andExpect(jsonPath("$.defaultAddress").value(true));

		mockMvc.perform(authenticated(get("/api/user/address"), ownerToken, "address-owner@example.com"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].label").value("Primary Home"))
				.andExpect(jsonPath("$[0].defaultAddress").value(true))
				.andExpect(jsonPath("$[1].label").value("Office"))
				.andExpect(jsonPath("$[1].defaultAddress").value(false));

		mockMvc.perform(authenticated(delete("/api/user/address/{addressId}", officeAddressId),
						ownerToken, "address-owner@example.com"))
				.andExpect(status().isNoContent());
		mockMvc.perform(authenticated(delete("/api/user/address/{addressId}", officeAddressId),
						ownerToken, "address-owner@example.com"))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/users/addresses"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void docsLoginIsPublicButSwaggerDocumentRequiresAuthentication() throws Exception {
		mockMvc.perform(get("/Users/login"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("User Service API")))
				.andExpect(content().string(containsString("/api/auth/login")))
				.andExpect(content().string(containsString("/api/auth/signup")))
				.andExpect(content().string(containsString("Create account")));

		mockMvc.perform(get("/swagger-ui/index.html"))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isUnauthorized());

		String signupRequest = """
				{
				  "email": "swagger@example.com",
				  "password": "secure-password-123",
				  "firstName": "Swagger",
				  "lastName": "User"
				}
				""";
		MvcResult signup = mockMvc.perform(post("/api/auth/signup")
						.contentType(MediaType.APPLICATION_JSON)
						.content(signupRequest))
				.andExpect(status().isCreated())
				.andReturn();
		String token = JsonPath.read(signup.getResponse().getContentAsString(), "$.accessToken");

		mockMvc.perform(authenticated(get("/v3/api-docs"), token, "swagger@example.com"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.servers[0].url").value("http://localhost:8080"))
				.andExpect(jsonPath("$.paths['/api/auth/signup']").exists())
				.andExpect(jsonPath("$.paths['/api/auth/login']").exists())
				.andExpect(jsonPath("$.paths['/api/auth/logout']").exists())
				.andExpect(jsonPath("$.paths['/api/user/address'].post").exists())
				.andExpect(jsonPath("$.paths['/api/user/address'].get").exists())
				.andExpect(jsonPath("$.paths['/api/user/address/{addressId}'].patch").exists())
				.andExpect(jsonPath("$.paths['/api/user/address/{addressId}'].delete").exists())
				.andExpect(jsonPath("$.paths['/api/users'].get.security[0].bearerAuth").exists())
				.andExpect(jsonPath("$.paths['/api/users'].delete").exists())
				.andExpect(jsonPath("$.paths['/api/users/me']").doesNotExist());
	}

	private String createUserAndGetToken(String email) throws Exception {
		String signupRequest = """
				{
				  "email": "%s",
				  "password": "secure-password-123",
				  "firstName": "Address",
				  "lastName": "User"
				}
				""".formatted(email);
		MvcResult signup = mockMvc.perform(post("/api/auth/signup")
						.contentType(MediaType.APPLICATION_JSON)
						.content(signupRequest))
				.andExpect(status().isCreated())
				.andReturn();
		return JsonPath.read(signup.getResponse().getContentAsString(), "$.accessToken");
	}

	private MockHttpServletRequestBuilder authenticated(
			MockHttpServletRequestBuilder request,
			String token,
			String email) {
		return authenticatedWithId(
				request,
				token,
				userRepository.findByEmail(email).orElseThrow().getId().toString());
	}

	private MockHttpServletRequestBuilder authenticatedWithId(
			MockHttpServletRequestBuilder request,
			String token,
			String userId) {
		return request
				.header("Authorization", "Bearer " + token)
				.header("X-User-Id", userId);
	}

	@TestConfiguration
	static class RevocationTestConfiguration {

		@Bean
		@Primary
		InMemoryTokenRevocationStore inMemoryTokenRevocationStore() {
			return new InMemoryTokenRevocationStore();
		}
	}

	static class InMemoryTokenRevocationStore implements TokenRevocationStore {

		private final ConcurrentHashMap<String, Instant> revokedTokens = new ConcurrentHashMap<>();

		@Override
		public void revoke(String tokenId, Duration ttl) {
			if (!ttl.isNegative() && !ttl.isZero()) {
				revokedTokens.put(tokenId, Instant.now().plus(ttl));
			}
		}

		@Override
		public boolean isRevoked(String tokenId) {
			Instant expiration = revokedTokens.get(tokenId);
			if (expiration == null) {
				return false;
			}
			if (!expiration.isAfter(Instant.now())) {
				revokedTokens.remove(tokenId, expiration);
				return false;
			}
			return true;
		}

		void clear() {
			revokedTokens.clear();
		}
	}
}
