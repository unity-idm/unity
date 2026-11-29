/*
 * Copyright (c) 2019 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */
package pl.edu.icm.unity.oauth.as.webauthz;

import static com.nimbusds.oauth2.sdk.pkce.CodeChallengeMethod.S256;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static pl.edu.icm.unity.oauth.as.OAuthSystemAttributesProvider.ALLOWED_RETURN_URI;
import static pl.edu.icm.unity.oauth.as.OAuthSystemAttributesProvider.ALLOWED_SCOPES;
import static pl.edu.icm.unity.oauth.as.OAuthSystemAttributesProvider.CLIENT_TYPE;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.assertj.core.util.Maps;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.nimbusds.oauth2.sdk.AuthorizationRequest;
import com.nimbusds.oauth2.sdk.ParseException;
import com.nimbusds.oauth2.sdk.ResponseType;
import com.nimbusds.oauth2.sdk.Scope;
import com.nimbusds.oauth2.sdk.client.ClientType;
import com.nimbusds.oauth2.sdk.id.ClientID;
import com.nimbusds.oauth2.sdk.pkce.CodeVerifier;
import com.nimbusds.openid.connect.sdk.OIDCScopeValue;
import com.nimbusds.openid.connect.sdk.Prompt;

import pl.edu.icm.unity.base.attribute.Attribute;
import pl.edu.icm.unity.base.attribute.AttributeExt;
import pl.edu.icm.unity.base.entity.Entity;
import pl.edu.icm.unity.base.entity.EntityParam;
import pl.edu.icm.unity.base.exceptions.EngineException;
import pl.edu.icm.unity.base.identity.IdentityTaV;
import pl.edu.icm.unity.engine.api.AttributesManagement;
import pl.edu.icm.unity.engine.api.EntityManagement;
import pl.edu.icm.unity.oauth.as.OAuthASProperties;
import pl.edu.icm.unity.oauth.as.OAuthAuthzContext;
import pl.edu.icm.unity.oauth.as.OAuthScopesService;
import pl.edu.icm.unity.oauth.as.OAuthSystemAttributesProvider;
import pl.edu.icm.unity.oauth.as.OAuthValidationException;
import pl.edu.icm.unity.oauth.as.SystemOAuthScopeProvidersRegistry;
import pl.edu.icm.unity.stdext.attr.BooleanAttributeSyntax;
import pl.edu.icm.unity.stdext.attr.StringAttribute;
import pl.edu.icm.unity.stdext.identity.UsernameIdentity;

public class OAuthWebRequestValidatorTest
{
	@Test
	public void shouldAcceptIpv4LoopbackRedirectWithDifferentPort() throws Exception
	{
		OAuthASProperties oauthConfig = getConfig();
		OAuthWebRequestValidator validator = getValidator(oauthConfig, "http://127.0.0.1/some/path");

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("http://127.0.0.1:1234/some/path"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, oauthConfig);

		Throwable error = catchThrowable(() -> validator.validate(context));

		assertThat(error).isNull();
	}

	@Test
	public void shouldAcceptIpv6LoopbackRedirectWithDifferentPort() throws Exception
	{
		OAuthASProperties oauthConfig = getConfig();
		OAuthWebRequestValidator validator = getValidator(oauthConfig, "http://[::1]/some/path");

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("http://[::1]:1234/some/path"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, oauthConfig);

		Throwable error = catchThrowable(() -> validator.validate(context));

		assertThat(error).isNull();
	}

	@Test
	public void shouldAcceptIpv4LoopbackRedirectWithDifferentScheme() throws Exception
	{
		OAuthASProperties oauthConfig = getConfig();
		OAuthWebRequestValidator validator = getValidator(oauthConfig, "https://127.0.0.1/some/path");

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("http://127.0.0.1/some/path"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, oauthConfig);

		Throwable error = catchThrowable(() -> validator.validate(context));

		assertThat(error).isNull();
	}

	@Test
	public void shouldAcceptIpv6LoopbackRedirectWithDifferentScheme() throws Exception
	{
		OAuthASProperties oauthConfig = getConfig();
		OAuthWebRequestValidator validator = getValidator(oauthConfig, "https://[::1]:1234/some/path");

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("http://[::1]:1234/some/path"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, oauthConfig);

		Throwable error = catchThrowable(() -> validator.validate(context));

		assertThat(error).isNull();
	}

	@Test
	public void shouldDenyIpv4LoopbackRedirectWithDifferentPath() throws Exception
	{
		OAuthASProperties oauthConfig = getConfig();
		OAuthWebRequestValidator validator = getValidator(oauthConfig, "http://127.0.0.1/some/path");

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("http://127.0.0.1/OTHER"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, oauthConfig);

		Throwable error = catchThrowable(() -> validator.validate(context));

		assertThat(error).isInstanceOf(OAuthValidationException.class);
	}

	@Test
	public void shouldDenyIpv6LoopbackRedirectWithDifferentPath() throws Exception
	{
		OAuthASProperties oauthConfig = getConfig();
		OAuthWebRequestValidator validator = getValidator(oauthConfig, "http://[::1]/some/path");

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("http://[::1]/OTHER"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, oauthConfig);

		Throwable error = catchThrowable(() -> validator.validate(context));

		assertThat(error).isInstanceOf(OAuthValidationException.class);
	}

	@Test
	public void shouldDenyNonLoopbackRedirectWithDifferentPort() throws Exception
	{
		OAuthASProperties oauthConfig = getConfig();
		OAuthWebRequestValidator validator = getValidator(oauthConfig, "http://222.2.2.2:1234");

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("http://222.2.2.2:9999"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, oauthConfig);

		Throwable error = catchThrowable(() -> validator.validate(context));

		assertThat(error).isInstanceOf(OAuthValidationException.class);
	}

	@Test
	public void shouldDenyPrivateUseURIWithoutDot() throws Exception
	{
		OAuthASProperties oauthConfig = getConfig();
		OAuthWebRequestValidator validator = getValidator(oauthConfig, "private:/some/path");

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("private:/some/path"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, oauthConfig);

		Throwable error = catchThrowable(() -> validator.validate(context));

		assertThat(error).isInstanceOf(OAuthValidationException.class);
	}
	
	@Test
	public void shouldDenyPrivateUseURIWithoutScheme() throws Exception
	{
		OAuthASProperties oauthConfig = getConfig();
		OAuthWebRequestValidator validator = getValidator(oauthConfig, "test.data.oidc-agent");

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("test.data.oidc-agent"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, oauthConfig);

		Throwable error = catchThrowable(() -> validator.validate(context));

		assertThat(error).isInstanceOf(OAuthValidationException.class);
	}

	@Test
	public void shouldAllowPrivateUseURIWithDot() throws Exception
	{
		OAuthASProperties oauthConfig = getConfig();
		OAuthWebRequestValidator validator = getValidator(oauthConfig, "private.scheme:/some/path");

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("private.scheme:/some/path"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, oauthConfig);

		Throwable error = catchThrowable(() -> validator.validate(context));

		assertThat(error).isNull();
	}

	@Test
	public void shouldSkipOfflineAccessIfNoConsentPrompt()
			throws EngineException, URISyntaxException, OAuthValidationException, ParseException
	{
		Properties config = new Properties();
		config.setProperty("unity.oauth2.as.scopes.99.name", OIDCScopeValue.OFFLINE_ACCESS.getValue());
		config.setProperty("unity.oauth2.as.issuerUri", "http://unity.example.com");

		OAuthASProperties props = new OAuthASProperties(config, null, null);
		OAuthWebRequestValidator validator = getValidator(props, "http://222.2.2.2:9999");

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("http://222.2.2.2:9999"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.scope(Scope.parse(OIDCScopeValue.OFFLINE_ACCESS.getValue()))
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, props);

		validator.validate(context);

		assertThat(context.getEffectiveRequestedScopes()
				.stream()
				.filter(s -> s.scope()
						.equals(OIDCScopeValue.OFFLINE_ACCESS.getValue()))
				.findAny()
				.isEmpty()).isTrue();

	}

	@Test
	public void shouldErrorWhenIdTokenClaimsSetAndOpenidIsNotConfigured()
			throws EngineException, URISyntaxException, OAuthValidationException, ParseException
	{
		Properties config = new Properties();
		config.setProperty("unity.oauth2.as.scopes.99.name", "profile");
		config.setProperty("unity.oauth2.as.issuerUri", "http://unity.example.com");

		OAuthASProperties props = new OAuthASProperties(config, null, null);
		OAuthWebRequestValidator validator = getValidator(props, "http://222.2.2.2:9999");

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("http://222.2.2.2:9999"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.scope(Scope.parse(OIDCScopeValue.PROFILE.getValue()))
						.customParameter("claims_in_tokens", "id_token")
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, props);
		Throwable error = catchThrowable(() -> validator.validate(context));
		assertThat(error).isNotNull();
	}

	@Test
	public void shouldErrorWhenTokenClaimsSetAndJWTIsNotConfigured()
			throws EngineException, URISyntaxException, OAuthValidationException, ParseException
	{
		Properties config = new Properties();
		config.setProperty("unity.oauth2.as.scopes.99.name", "profile");
		config.setProperty("unity.oauth2.as.issuerUri", "http://unity.example.com");
		config.setProperty("unity.oauth2.as.tokenFormat", "PLAIN");

		OAuthASProperties props = new OAuthASProperties(config, null, null);
		OAuthWebRequestValidator validator = getValidator(props, "http://222.2.2.2:9999");

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("http://222.2.2.2:9999"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.scope(Scope.parse(OIDCScopeValue.PROFILE.getValue()))
						.customParameter("claims_in_tokens", "token")
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, props);
		Throwable error = catchThrowable(() -> validator.validate(context));
		assertThat(error).isNotNull();
	}

	@Test
	public void shouldTrimScopesToAllowedByIdpAndClient()
			throws EngineException, URISyntaxException, OAuthValidationException, ParseException
	{
		Properties config = new Properties();
		config.setProperty("unity.oauth2.as.scopes.1.name", "Scope1");
		config.setProperty("unity.oauth2.as.scopes.2.name", "ToSkip1");
		config.setProperty("unity.oauth2.as.scopes.3.name", "ToSkip2");
		config.setProperty("unity.oauth2.as.issuerUri", "http://unity.example.com");
		config.setProperty("unity.oauth2.as.refreshTokenIssuePolicy", "NEVER");

		OAuthASProperties props = new OAuthASProperties(config, null, null);
		OAuthWebRequestValidator validator = getValidator(props, "http://222.2.2.2:9999",
				Optional.of(Arrays.asList("Scope1")), Optional.empty());

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("http://222.2.2.2:9999"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.scope(Scope.parse("Scope1 ToSkip1 ToSkip2 ToSkip3"))
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, props);

		validator.validate(context);

		assertThat(context.getEffectiveRequestedScopes()
				.size()).isEqualTo(1);
		assertThat(context.getEffectiveRequestedScopes()
				.iterator()
				.next()
				.scope()).isEqualTo("Scope1");
	}

	@Test
	public void shouldTrimScopesToAllowedByIdp()
			throws EngineException, URISyntaxException, OAuthValidationException, ParseException
	{
		Properties config = new Properties();
		config.setProperty("unity.oauth2.as.scopes.1.name", "Scope1");
		config.setProperty("unity.oauth2.as.scopes.2.name", "Scope2");
		config.setProperty("unity.oauth2.as.scopes.3.name", "ToSkip4");
		config.setProperty("unity.oauth2.as.issuerUri", "http://unity.example.com");
		config.setProperty("unity.oauth2.as.refreshTokenIssuePolicy", "NEVER");

		OAuthASProperties props = new OAuthASProperties(config, null, null);
		OAuthWebRequestValidator validator = getValidator(props, "http://222.2.2.2:9999", Optional.empty(), Optional.empty());

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("http://222.2.2.2:9999"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.scope(Scope.parse("Scope1 ToSkip1 ToSkip2 Scope2"))
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, props);

		validator.validate(context);

		assertThat(context.getEffectiveRequestedScopes()
				.size()).isEqualTo(2);
		assertThat(context.getEffectiveRequestedScopes()
				.stream()
				.map(s -> s.scope())
				.collect(Collectors.toSet())).contains("Scope1", "Scope2");
	}

	@Test
	public void shouldTrimScopesToAllowedByIdpWithPattern()
			throws EngineException, URISyntaxException, OAuthValidationException, ParseException
	{
		Properties config = new Properties();
		config.setProperty("unity.oauth2.as.scopes.1.name", "scope.*foo.?");
		config.setProperty("unity.oauth2.as.scopes.1.isPattern", "true");
		config.setProperty("unity.oauth2.as.scopes.2.name", "Scope2");
		config.setProperty("unity.oauth2.as.scopes.3.name", "ToSkip4");
		config.setProperty("unity.oauth2.as.issuerUri", "http://unity.example.com");
		config.setProperty("unity.oauth2.as.refreshTokenIssuePolicy", "NEVER");

		OAuthASProperties props = new OAuthASProperties(config, null, null);
		OAuthWebRequestValidator validator = getValidator(props, "http://222.2.2.2:9999", Optional.empty(), Optional.empty());

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("http://222.2.2.2:9999"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.scope(Scope.parse("scopeAAfooB ToSkip1 ToSkip2 Scope2"))
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, props);

		validator.validate(context);

		assertThat(context.getEffectiveRequestedScopes()
				.size()).isEqualTo(2);
		assertThat(context.getEffectiveRequestedScopesList()).contains("scopeAAfooB", "Scope2");
	}

	@Test
	public void shouldTrimScopesToAllowedByIdpAsRegularString()
			throws EngineException, URISyntaxException, OAuthValidationException, ParseException
	{
		Properties config = new Properties();
		config.setProperty("unity.oauth2.as.scopes.1.name", "scope.*foo.?");
		config.setProperty("unity.oauth2.as.scopes.1.isPattern", "false");
		config.setProperty("unity.oauth2.as.scopes.2.name", "Scope2");
		config.setProperty("unity.oauth2.as.scopes.3.name", "ToSkip4");
		config.setProperty("unity.oauth2.as.issuerUri", "http://unity.example.com");
		config.setProperty("unity.oauth2.as.refreshTokenIssuePolicy", "NEVER");

		OAuthASProperties props = new OAuthASProperties(config, null, null);
		OAuthWebRequestValidator validator = getValidator(props, "http://222.2.2.2:9999", Optional.empty(), Optional.empty());

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("http://222.2.2.2:9999"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.scope(Scope.parse("scopeAAfooB ToSkip1 ToSkip2 Scope2"))
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, props);

		validator.validate(context);

		assertThat(context.getEffectiveRequestedScopes()
				.size()).isEqualTo(1);
		assertThat(context.getEffectiveRequestedScopesList()).contains("Scope2");
	}

	@Test
	public void shouldGetFirstMatchingPatternScope()
			throws EngineException, URISyntaxException, OAuthValidationException, ParseException
	{
		Properties config = new Properties();
		config.setProperty("unity.oauth2.as.scopes.1.name", "scope.*");
		config.setProperty("unity.oauth2.as.scopes.1.isPattern", "true");
		config.setProperty("unity.oauth2.as.scopes.1.description", "scope1");
		config.setProperty("unity.oauth2.as.scopes.2.name", "scope?b");
		config.setProperty("unity.oauth2.as.scopes.2.description", "scope2");
		config.setProperty("unity.oauth2.as.scopes.2.isPattern", "true");
		config.setProperty("unity.oauth2.as.issuerUri", "http://unity.example.com");
		config.setProperty("unity.oauth2.as.refreshTokenIssuePolicy", "NEVER");

		OAuthASProperties props = new OAuthASProperties(config, null, null);
		OAuthWebRequestValidator validator = getValidator(props, "http://222.2.2.2:9999", Optional.empty(), Optional.empty());

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("http://222.2.2.2:9999"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.scope(Scope.parse("scope1b"))
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, props);

		validator.validate(context);

		assertThat(context.getEffectiveRequestedScopes()
				.size()).isEqualTo(1);
		assertThat(context.getEffectiveRequestedScopes()
				.stream()
				.map(s -> s.scopeDefinition().description())
				.collect(Collectors.toSet())).contains("scope1");
	}

	@Test
	public void shouldGetFirstMatchingPatternScopeForRequestedPatternScopeByClientWithNotAllowedPatternScopes()
			throws EngineException, URISyntaxException, OAuthValidationException, ParseException
	{
		Properties config = new Properties();
		config.setProperty("unity.oauth2.as.scopes.1.name", "read/dir/.*");
		config.setProperty("unity.oauth2.as.scopes.1.isPattern", "true");
		config.setProperty("unity.oauth2.as.scopes.1.description", "scope1");
		config.setProperty("unity.oauth2.as.scopes.2.name", "scope?b");
		config.setProperty("unity.oauth2.as.scopes.2.description", "scope2");
		config.setProperty("unity.oauth2.as.scopes.2.isPattern", "true");
		config.setProperty("unity.oauth2.as.issuerUri", "http://unity.example.com");
		config.setProperty("unity.oauth2.as.refreshTokenIssuePolicy", "NEVER");

		OAuthASProperties props = new OAuthASProperties(config, null, null);
		OAuthWebRequestValidator validator = getValidator(props, "http://222.2.2.2:9999", Optional.empty(), Optional.empty());

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("http://222.2.2.2:9999"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.scope(Scope.parse("read/dir/subdir/.*"))
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, props);

		validator.validate(context);

		assertThat(context.getEffectiveRequestedScopes()
				.size()).isEqualTo(1);
		assertThat(context.getEffectiveRequestedScopes()
				.stream()
				.map(s -> s.scope())
				.collect(Collectors.toSet())).contains("read/dir/subdir/.*");
		assertThat(context.getEffectiveRequestedScopes()
				.stream()
				.map(s -> s.pattern())
				.collect(Collectors.toSet())).doesNotContain(true);
		
	}

	@Test
	public void shouldGetFirstMatchingPatternScopeForRequestedPatternScopeByClientWithAllowedPScopes()
			throws EngineException, URISyntaxException, OAuthValidationException, ParseException
	{
		Properties config = new Properties();
		config.setProperty("unity.oauth2.as.scopes.1.name", "read/dir/.*");
		config.setProperty("unity.oauth2.as.scopes.1.isPattern", "true");
		config.setProperty("unity.oauth2.as.scopes.1.description", "scope1");
		config.setProperty("unity.oauth2.as.scopes.2.name", "scope?b");
		config.setProperty("unity.oauth2.as.scopes.2.description", "scope2");
		config.setProperty("unity.oauth2.as.scopes.2.isPattern", "true");
		config.setProperty("unity.oauth2.as.issuerUri", "http://unity.example.com");
		config.setProperty("unity.oauth2.as.refreshTokenIssuePolicy", "NEVER");

		OAuthASProperties props = new OAuthASProperties(config, null, null);
		OAuthWebRequestValidator validator = getValidator(props, "http://222.2.2.2:9999", Optional.empty(),
				Optional.of(List.of(new AttributeExt(
						new Attribute(OAuthSystemAttributesProvider.CAN_RECEIVE_PATTERN_SCOPES,
								BooleanAttributeSyntax.ID, "/oauth-clients", List.of("true")),
						false))));

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("http://222.2.2.2:9999"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.scope(Scope.parse("read/dir/subdir/.*"))
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, props);

		validator.validate(context);

		assertThat(context.getEffectiveRequestedScopes()
				.size()).isEqualTo(1);
		assertThat(context.getEffectiveRequestedScopes().iterator().next().scope()).isEqualTo("read/dir/subdir/.*");
		assertThat(context.getEffectiveRequestedScopes().iterator().next().pattern()).isEqualTo(true);

		
	}

	@Test
	public void shouldProcessOfflineAccessIfConsentPrompt()
			throws EngineException, URISyntaxException, OAuthValidationException, ParseException
	{
		Properties config = new Properties();
		config.setProperty("unity.oauth2.as.scopes.99.name", OIDCScopeValue.OFFLINE_ACCESS.getValue());
		config.setProperty("unity.oauth2.as.issuerUri", "http://unity.example.com");

		OAuthASProperties props = new OAuthASProperties(config, null, null);
		OAuthWebRequestValidator validator = getValidator(props, "http://222.2.2.2:9999");

		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI("http://222.2.2.2:9999"))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.prompt(Prompt.parse(Prompt.Type.CONSENT.toString()))
						.scope(Scope.parse(OIDCScopeValue.OFFLINE_ACCESS.getValue()))
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, props);

		validator.validate(context);

		assertThat(context.getEffectiveRequestedScopes()
				.stream()
				.filter(s -> s.scope()
						.equals(OIDCScopeValue.OFFLINE_ACCESS.getValue()))
				.findAny()
				.isEmpty()).isFalse();
	}

	@ParameterizedTest
	@MethodSource("loopbackRedirectCases")
	void shouldValidatePublicClientLoopbackRedirect(LoopbackRedirectCase redirectCase) throws Exception
	{
		OAuthASProperties oauthConfig = getConfig();
		OAuthWebRequestValidator validator = getValidator(oauthConfig, redirectCase.registeredURI());
		AuthorizationRequest request = new AuthorizationRequest.Builder(new ResponseType("code"),
				new ClientID("client")).redirectionURI(new URI(redirectCase.requestedURI()))
						.codeChallenge(new CodeVerifier("~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"), S256)
						.build();
		OAuthAuthzContext context = new OAuthAuthzContext(request, oauthConfig);

		Throwable error = catchThrowable(() -> validator.validate(context));

		if (redirectCase.accepted())
			assertThat(error).isNull();
		else
			assertThat(error).isInstanceOf(OAuthValidationException.class);
	}

	private static Stream<LoopbackRedirectCase> loopbackRedirectCases()
	{
		return Stream.of(
				denied("http://127.0.0.1/some/path", "https://attacker.example/some/path"),
				denied("http://[::1]/some/path", "https://attacker.example/some/path"),
				denied("https://127.0.0.1/some/path", "https://attacker.example:1234/some/path"),
				denied("http://127.0.0.1/some/path", "http://attacker.example/some/path"),
				denied("http://127.0.0.1/some/path", "https://localhost/some/path"),
				denied("http://127.0.0.1/some/path", "http://[::1]:1234/some/path"),
				denied("http://[::1]/some/path", "http://127.0.0.1:1234/some/path"),
				denied("http://127.0.0.1/some/path", "http://127.0.0.1:1234/some/path?injected=1"),
				denied("http://127.0.0.1/some/path?a=1", "http://127.0.0.1:1234/some/path?a=2"),
				denied("http://127.0.0.1/some/path", "ftp://127.0.0.1/some/path"),
				denied("com.example.app:/some/path", "http://127.0.0.1:1234/some/path"),
				accepted("http://127.0.0.1/some/path?a=1", "http://127.0.0.1:1234/some/path?a=1"),
				accepted("https://127.0.0.1/some/path", "http://127.0.0.1:1234/some/path"),
				accepted("http://[::1]/some/path", "https://[::1]:1234/some/path"));
	}

	private static LoopbackRedirectCase denied(String registeredURI, String requestedURI)
	{
		return LoopbackRedirectCase.builder()
				.withRegisteredURI(registeredURI)
				.withRequestedURI(requestedURI)
				.withAccepted(false)
				.build();
	}

	private static LoopbackRedirectCase accepted(String registeredURI, String requestedURI)
	{
		return LoopbackRedirectCase.builder()
				.withRegisteredURI(registeredURI)
				.withRequestedURI(requestedURI)
				.withAccepted(true)
				.build();
	}

	record LoopbackRedirectCase(String registeredURI, String requestedURI, boolean accepted)
	{
		static Builder builder()
		{
			return new Builder();
		}

		@Override
		public String toString()
		{
			return (accepted ? "accept " : "deny ") + requestedURI + " for registered " + registeredURI;
		}

		static class Builder
		{
			private String registeredURI;
			private String requestedURI;
			private boolean accepted;

			Builder withRegisteredURI(String registeredURI)
			{
				this.registeredURI = registeredURI;
				return this;
			}

			Builder withRequestedURI(String requestedURI)
			{
				this.requestedURI = requestedURI;
				return this;
			}

			Builder withAccepted(boolean accepted)
			{
				this.accepted = accepted;
				return this;
			}

			LoopbackRedirectCase build()
			{
				return new LoopbackRedirectCase(registeredURI, requestedURI, accepted);
			}
		}
	}

	private static OAuthASProperties getConfig()
	{
		Properties config = new Properties();
		config.setProperty("unity.oauth2.as.refreshTokenIssuePolicy", "NEVER");
		config.setProperty("unity.oauth2.as.issuerUri", "http://unity.example.com");
		config.setProperty("unity.oauth2.as.signingAlgorithm", "HS256");
		config.setProperty("unity.oauth2.as.signingSecret",
				"~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~");
		return new OAuthASProperties(config, null, null);
	}

	private static OAuthWebRequestValidator getValidator(OAuthASProperties oauthConfig, String authorizedURI)
			throws EngineException
	{
		return getValidator(oauthConfig, authorizedURI, Optional.empty(), Optional.empty());
	}

	private static OAuthWebRequestValidator getValidator(OAuthASProperties oauthConfig, String authorizedURI,
			Optional<List<String>> allowedScopes, Optional<List<AttributeExt>> attributes) throws EngineException
	{
		AttributesManagement attributesMan = mock(AttributesManagement.class);
		EntityManagement identitiesMan = mock(EntityManagement.class);
		Entity client = mock(Entity.class);

		when(identitiesMan.getEntity(any())).thenReturn(client);

		EntityParam clientEntity = new EntityParam(new IdentityTaV(UsernameIdentity.ID, "client"));
		when(identitiesMan.getGroups(eq(clientEntity))).thenReturn(Maps.newHashMap("/oauth-clients", null));

		List<AttributeExt> result = new ArrayList<>();

		result.add(new AttributeExt(StringAttribute.of(ALLOWED_RETURN_URI, "/oauth-clients", authorizedURI), true));

		result.add(new AttributeExt(StringAttribute.of(CLIENT_TYPE, "/oauth-clients", ClientType.PUBLIC.name()), true));

		allowedScopes.ifPresent(
				sc -> result.add(new AttributeExt(StringAttribute.of(ALLOWED_SCOPES, "/oauth-clients", sc), true)));

		attributes.ifPresent(result::addAll);

		when(attributesMan.getAllAttributes(eq(clientEntity), anyBoolean(), anyString(), any(), anyBoolean()))
				.thenReturn(result);

		return new OAuthWebRequestValidator(oauthConfig, identitiesMan, attributesMan,
				new OAuthScopesService(mock(SystemOAuthScopeProvidersRegistry.class)));
	}
}
