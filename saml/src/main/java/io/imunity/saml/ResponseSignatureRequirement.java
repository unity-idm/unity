/*
 * Copyright (c) 2026 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */

package io.imunity.saml;

import java.util.List;
import java.util.stream.Stream;

import eu.unicore.samly2.exceptions.SAMLValidationException;
import eu.unicore.samly2.messages.SAMLVerifiableElement;
import eu.unicore.samly2.trust.SamlTrustChecker;
import eu.unicore.samly2.validators.SSOAuthnResponseValidator;
import xmlbeans.org.oasis.saml2.assertion.AssertionDocument;
import xmlbeans.org.oasis.saml2.assertion.AssertionType;
import xmlbeans.org.oasis.saml2.protocol.ResponseType;

/**
 * Applies to every SAML binding the rule which samly2 enforces only for HTTP-POST: an already validated
 * SSO authentication response must be trusted on its own (i.e. signed, for signature based trust checkers),
 * or all of its accepted assertions must be signed. Signatures which are present are verified by samly2.
 */
public class ResponseSignatureRequirement
{
	private ResponseSignatureRequirement()
	{
	}

	public static void assertTrustedResponseOrSignedAssertions(SamlTrustChecker trustChecker,
			SAMLVerifiableElement verifiableResponse, ResponseType response, SSOAuthnResponseValidator validator)
			throws SAMLValidationException
	{
		if (trustChecker.checkTrust(verifiableResponse, response).isTrustEstablished())
			return;
		List<AssertionType> unsigned = Stream.concat(validator.getAuthNAssertions().stream(),
						validator.getOtherAssertions().stream())
				.map(AssertionDocument::getAssertion)
				.filter(assertion -> assertion.getSignature() == null || assertion.getSignature().isNil())
				.toList();
		if (!unsigned.isEmpty())
			throw new SAMLValidationException("Neither the SAML response nor all of its assertions are signed, "
					+ "while at least one of them must be. Unsigned assertion: " + unsigned.getFirst().getID());
	}
}
