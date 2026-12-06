/*
 * Copyright (c) 2020 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */
package pl.edu.icm.unity.oauth.as.token.access;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.nimbusds.oauth2.sdk.token.AccessToken;

import pl.edu.icm.unity.base.entity.EntityParam;
import pl.edu.icm.unity.base.exceptions.EngineException;
import pl.edu.icm.unity.base.identity.IllegalIdentityValueException;
import pl.edu.icm.unity.base.token.Token;
import pl.edu.icm.unity.base.utils.Log;
import pl.edu.icm.unity.engine.api.exceptions.IllegalTypeException;
import pl.edu.icm.unity.engine.api.token.SecuredTokensManagement;
import pl.edu.icm.unity.engine.api.token.TokensManagement;
import pl.edu.icm.unity.oauth.as.OAuthToken;
import pl.edu.icm.unity.oauth.as.token.BearerJWTAccessToken;
import pl.edu.icm.unity.store.api.TokenDAO.TokenNotFoundException;

/**
 * Built on top of generic token storage handles access to persisted OAuth tokens.
 */
@Component
public class OAuthAccessTokenRepository
{
	private static final Logger log = Log.getLogger(Log.U_SERVER_OAUTH, OAuthAccessTokenRepository.class);
	public static final String INTERNAL_ACCESS_TOKEN = "oauth2Access";
	private final TokensManagement tokensMan;
	private final SecuredTokensManagement securedTokensManagement;
	
	@Autowired
	public OAuthAccessTokenRepository(TokensManagement tokensMan, SecuredTokensManagement securedTokensManagement)
	{
		this.tokensMan = tokensMan;
		this.securedTokensManagement = securedTokensManagement;
	}

	public void storeAccessToken(AccessToken accessToken, OAuthToken internalToken, EntityParam owner, 
			Date now, Date expiration) throws IllegalIdentityValueException, IllegalTypeException, JsonProcessingException
	{
		tokensMan.addToken(INTERNAL_ACCESS_TOKEN, getTokenUniqueKey(accessToken), 
				owner, internalToken.getSerialized(), now, expiration);
	}
	
	public void updateAccessTokenExpiration(Token rawToken, Date newExpiryDate)
	{
		if (!INTERNAL_ACCESS_TOKEN.equals(rawToken.getType()))
			throw new IllegalArgumentException("Only access token can be updated with this method");
		tokensMan.updateToken(INTERNAL_ACCESS_TOKEN, rawToken.getValue(), 
				newExpiryDate, 
				rawToken.getContents());
	}
	
	public Token readAccessToken(String tokenValue)
	{
		Optional<String> jwtId = tryGetJWTID(tokenValue);
		if (jwtId.isEmpty())
			return tokensMan.getTokenById(INTERNAL_ACCESS_TOKEN, tokenValue);
		Token token = tokensMan.getTokenById(INTERNAL_ACCESS_TOKEN, jwtId.get());
		assertStoredJWTMatchesPresented(token, tokenValue, jwtId.get());
		return token;
	}

	private void assertStoredJWTMatchesPresented(Token token, String presentedValue, String jwtId)
	{
		String storedValue = OAuthToken.getInstanceFromJson(token.getContents()).getAccessToken();
		if (!isSameTokenValue(presentedValue, storedValue))
		{
			log.warn("Presented JWT access token with jti {} does not match the issued token, rejecting it", jwtId);
			throw new TokenNotFoundException("Access token not found");
		}
	}

	private static boolean isSameTokenValue(String presented, String stored)
	{
		return stored != null && MessageDigest.isEqual(
				presented.getBytes(StandardCharsets.UTF_8), stored.getBytes(StandardCharsets.UTF_8));
	}
	
	private Optional<String> tryGetJWTID(String tokenValue)
	{
		return BearerJWTAccessToken.tryParseJWTClaimSet(tokenValue).map(claimSet -> claimSet.getJWTID());
	}

	public void removeAccessToken(String tokenKey)
	{
		tokensMan.removeToken(INTERNAL_ACCESS_TOKEN, tokenKey);
	}
	
	public List<Token> getAllAccessTokens() throws EngineException
	{
		return securedTokensManagement.getAllTokens(INTERNAL_ACCESS_TOKEN);
	}

	public List<Token> getOwnedAccessTokens() throws EngineException
	{
		return securedTokensManagement.getOwnedTokens(INTERNAL_ACCESS_TOKEN);
	}

	
	private static String getTokenUniqueKey(AccessToken token)
	{
		if (token instanceof BearerJWTAccessToken)
		{
			return ((BearerJWTAccessToken)token).getClaimsSet().getJWTID();
		} else
		{
			return token.getValue();
		}
	}

	public void removeWithAuthorization(String value) throws EngineException
	{
		securedTokensManagement.removeToken(INTERNAL_ACCESS_TOKEN, value);
		
	}

	public void removeOwnedByClient(long clientId, long userId) throws EngineException
	{
		List<Token> ownedTokens = tokensMan.getOwnedTokens(INTERNAL_ACCESS_TOKEN, new EntityParam(userId));
		for (Token token : ownedTokens)
		{
			OAuthToken oauthToken = OAuthToken.getInstanceFromJson(token.getContents());
			if (oauthToken.getClientId() == clientId)
			{
				tokensMan.removeToken(token.getType(), token.getValue());
			}
		}
	}
}
