/*
 * Copyright (c) 2026 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */

package pl.edu.icm.unity.oauth.as.token;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import pl.edu.icm.unity.base.authn.AuthenticationRealm;
import pl.edu.icm.unity.base.authn.RememberMePolicy;
import pl.edu.icm.unity.engine.api.authn.InvocationContext;
import pl.edu.icm.unity.engine.api.authn.LoginSession;
import pl.edu.icm.unity.engine.api.idp.IdPEngine;
import pl.edu.icm.unity.engine.api.translation.out.TranslationResult;
import pl.edu.icm.unity.oauth.as.OAuthASProperties;
import pl.edu.icm.unity.oauth.as.OAuthRequestValidator;
import pl.edu.icm.unity.oauth.as.OAuthSystemAttributesProvider.GrantFlow;
import pl.edu.icm.unity.oauth.as.OAuthToken;

class ClientCredentialsProcessorTest
{
	private final OAuthRequestValidator requestValidator = mock(OAuthRequestValidator.class);
	private final IdPEngine idpEngine = mock(IdPEngine.class);
	private final OAuthASProperties config = mock(OAuthASProperties.class);

	@BeforeEach
	void setUp() throws Exception
	{
		setupClientLoginSession();
		when(requestValidator.getAttributesNoAuthZ(any())).thenReturn(Map.of());
		when(requestValidator.getAllowedFlows(any())).thenReturn(Set.of(GrantFlow.client));
		when(idpEngine.obtainUserInformationWithEnrichingImport(any(), any(), any(), anyString(), any(), anyString(),
				anyString(), anyBoolean(), any(), any())).thenReturn(new TranslationResult());
	}

	@AfterEach
	void tearDown()
	{
		InvocationContext.setCurrent(null);
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = { " " })
	void shouldIssueTokenWithEmptyEffectiveScopeWhenScopeIsNotRequested(String scope) throws Exception
	{
		ClientCredentialsProcessor processor = new ClientCredentialsProcessor(requestValidator, idpEngine, config);

		OAuthToken token = processor.processClientFlowRequest(scope);

		assertThat(token.getEffectiveScope()).isEmpty();
		assertThat(token.getEffectiveScopeAsString()).isEmpty();
		assertThat(token.getClientUsername()).isEqualTo("client1");
	}

	private static void setupClientLoginSession()
	{
		AuthenticationRealm realm = new AuthenticationRealm("foo", "", 5, 10, RememberMePolicy.disallow, 1, 1000);
		InvocationContext ctx = new InvocationContext(null, realm, Collections.emptyList());
		LoginSession loginSession = new LoginSession("sid", new Date(), 1000, 100L, "foo", null, null, null);
		loginSession.addAuthenticatedIdentities(List.of("client1"));
		ctx.setLoginSession(loginSession);
		InvocationContext.setCurrent(ctx);
	}
}
