/*
 * Copyright (c) 2020 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */
package pl.edu.icm.unity.oauth.as.token.access;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Date;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.nimbusds.oauth2.sdk.client.ClientType;
import com.nimbusds.oauth2.sdk.token.AccessToken;

import pl.edu.icm.unity.base.entity.EntityParam;
import pl.edu.icm.unity.base.token.Token;
import pl.edu.icm.unity.oauth.as.MockTokensMan;
import pl.edu.icm.unity.oauth.as.OAuthASProperties.AccessTokenFormat;
import pl.edu.icm.unity.oauth.as.OAuthToken;
import pl.edu.icm.unity.oauth.as.token.BaseOAuthResource;
import pl.edu.icm.unity.store.api.TokenDAO.TokenNotFoundException;

public class OAuthTokenRepositoryTest
{
	private OAuthAccessTokenRepository repository;

	@BeforeEach
	void setUp()
	{
		repository = new OAuthAccessTokenRepository(new MockTokensMan(), null);
	}

	@Test
	public void shouldReadStoredJWTToken() throws Exception
	{
		// given
		OAuthToken oauthToken = createOAuthToken();
		AccessToken accessToken = createAccessToken(AccessTokenFormat.JWT, oauthToken);
		oauthToken.setAccessToken(accessToken.getValue());
		store(accessToken, oauthToken);

		// when
		Token loadedToken = repository.readAccessToken(accessToken.getValue());

		// then
		assertThat(loadedToken).isNotNull();
		OAuthToken loadedOauthToken = BaseOAuthResource.parseInternalToken(loadedToken);
		assertThat(loadedOauthToken).isEqualTo(oauthToken);
	}

	@Test
	public void shouldRejectJWTWithMatchingJtiButDifferentContent() throws Exception
	{
		// given
		OAuthToken oauthToken = createOAuthToken();
		AccessToken accessToken = createAccessToken(AccessTokenFormat.JWT, oauthToken);
		oauthToken.setAccessToken(accessToken.getValue());
		store(accessToken, oauthToken);
		AccessToken otherToken = createAccessToken(AccessTokenFormat.JWT, createOAuthToken());
		String forgedToken = withSignatureOf(accessToken.getValue(), otherToken.getValue());

		// when, then
		assertThatThrownBy(() -> repository.readAccessToken(forgedToken))
				.isInstanceOf(TokenNotFoundException.class);
	}

	@Test
	public void shouldRejectJWTWhenStoredTokenHasNoValue() throws Exception
	{
		// given
		OAuthToken oauthToken = createOAuthToken();
		AccessToken accessToken = createAccessToken(AccessTokenFormat.JWT, oauthToken);
		store(accessToken, oauthToken);

		// when, then
		assertThatThrownBy(() -> repository.readAccessToken(accessToken.getValue()))
				.isInstanceOf(TokenNotFoundException.class);
	}

	@Test
	public void shouldReadStoredPlainToken() throws Exception
	{
		// given
		OAuthToken oauthToken = createOAuthToken();
		AccessToken accessToken = createAccessToken(AccessTokenFormat.PLAIN, oauthToken);
		oauthToken.setAccessToken(accessToken.getValue());
		store(accessToken, oauthToken);

		// when
		Token loadedToken = repository.readAccessToken(accessToken.getValue());

		// then
		assertThat(BaseOAuthResource.parseInternalToken(loadedToken)).isEqualTo(oauthToken);
	}

	private static OAuthToken createOAuthToken()
	{
		OAuthToken oauthToken = AccessTokenFactoryTest.getFakeToken();
		oauthToken.setClientType(ClientType.CONFIDENTIAL);
		return oauthToken;
	}

	private static AccessToken createAccessToken(AccessTokenFormat format, OAuthToken oauthToken) throws Exception
	{
		return AccessTokenFactoryTest.getFactory(format).create(oauthToken, new Date(100));
	}

	private void store(AccessToken accessToken, OAuthToken oauthToken) throws Exception
	{
		repository.storeAccessToken(accessToken, oauthToken, new EntityParam(100L), new Date(100),
				new Date(Long.MAX_VALUE));
	}

	private static String withSignatureOf(String jwt, String signatureSourceJwt)
	{
		String headerAndPayload = jwt.substring(0, jwt.lastIndexOf('.'));
		String signature = signatureSourceJwt.substring(signatureSourceJwt.lastIndexOf('.'));
		return headerAndPayload + signature;
	}
}
