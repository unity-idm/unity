/*
 * Copyright (c) 2026 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */

package io.imunity.saml;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import eu.unicore.samly2.exceptions.SAMLValidationException;
import eu.unicore.samly2.messages.SAMLVerifiableElement;
import eu.unicore.samly2.trust.ResponseTrustCheckResult;
import eu.unicore.samly2.trust.SamlTrustChecker;
import eu.unicore.samly2.validators.SSOAuthnResponseValidator;
import xmlbeans.org.oasis.saml2.assertion.AssertionDocument;
import xmlbeans.org.oasis.saml2.protocol.ResponseDocument;
import xmlbeans.org.oasis.saml2.protocol.ResponseType;

class ResponseSignatureRequirementTest
{
	private static final SAMLVerifiableElement RESPONSE = mock(SAMLVerifiableElement.class);
	private static final ResponseType RESPONSE_XML = ResponseDocument.Factory.newInstance().addNewResponse();

	@ParameterizedTest
	@MethodSource("acceptedResponses")
	void shouldAcceptTrustedResponseOrSignedAssertions(SignatureCase signatureCase) throws Exception
	{
		SamlTrustChecker trustChecker = trustChecker(signatureCase.responseTrusted());
		SSOAuthnResponseValidator validator = validator(signatureCase);

		assertThatCode(() -> ResponseSignatureRequirement.assertTrustedResponseOrSignedAssertions(trustChecker,
				RESPONSE, RESPONSE_XML, validator)).doesNotThrowAnyException();
	}

	@ParameterizedTest
	@MethodSource("rejectedResponses")
	void shouldRejectUntrustedResponseWithUnsignedAssertion(SignatureCase signatureCase) throws Exception
	{
		SamlTrustChecker trustChecker = trustChecker(signatureCase.responseTrusted());
		SSOAuthnResponseValidator validator = validator(signatureCase);

		assertThatThrownBy(() -> ResponseSignatureRequirement.assertTrustedResponseOrSignedAssertions(trustChecker,
				RESPONSE, RESPONSE_XML, validator))
				.isInstanceOf(SAMLValidationException.class)
				.hasMessageContaining("unsigned-");
	}

	private static Stream<SignatureCase> acceptedResponses()
	{
		return Stream.of(
				SignatureCase.builder()
						.withResponseTrusted(true)
						.withAuthnAssertions(List.of(assertion("unsigned-authn", false)))
						.withOtherAssertions(List.of(assertion("unsigned-attr", false)))
						.build(),
				SignatureCase.builder()
						.withResponseTrusted(false)
						.withAuthnAssertions(List.of(assertion("signed-authn", true)))
						.withOtherAssertions(List.of(assertion("signed-attr", true)))
						.build(),
				SignatureCase.builder()
						.withResponseTrusted(false)
						.withAuthnAssertions(List.of(assertion("signed-authn", true)))
						.withOtherAssertions(List.of())
						.build());
	}

	private static Stream<SignatureCase> rejectedResponses()
	{
		return Stream.of(
				SignatureCase.builder()
						.withResponseTrusted(false)
						.withAuthnAssertions(List.of(assertion("unsigned-authn", false)))
						.withOtherAssertions(List.of())
						.build(),
				SignatureCase.builder()
						.withResponseTrusted(false)
						.withAuthnAssertions(List.of(assertion("signed-authn", true)))
						.withOtherAssertions(List.of(assertion("unsigned-attr", false)))
						.build(),
				SignatureCase.builder()
						.withResponseTrusted(false)
						.withAuthnAssertions(List.of(assertion("signed-authn", true),
								assertion("unsigned-authn", false)))
						.withOtherAssertions(List.of())
						.build());
	}

	private static SamlTrustChecker trustChecker(boolean responseTrusted) throws SAMLValidationException
	{
		SamlTrustChecker trustChecker = mock(SamlTrustChecker.class);
		when(trustChecker.checkTrust(RESPONSE, RESPONSE_XML))
				.thenReturn(new ResponseTrustCheckResult(responseTrusted));
		return trustChecker;
	}

	private static SSOAuthnResponseValidator validator(SignatureCase signatureCase)
	{
		SSOAuthnResponseValidator validator = mock(SSOAuthnResponseValidator.class);
		when(validator.getAuthNAssertions()).thenReturn(signatureCase.authnAssertions());
		when(validator.getOtherAssertions()).thenReturn(signatureCase.otherAssertions());
		return validator;
	}

	private static AssertionDocument assertion(String id, boolean signed)
	{
		AssertionDocument assertionDoc = AssertionDocument.Factory.newInstance();
		assertionDoc.addNewAssertion().setID(id);
		if (signed)
			assertionDoc.getAssertion().addNewSignature();
		return assertionDoc;
	}

	record SignatureCase(boolean responseTrusted, List<AssertionDocument> authnAssertions,
			List<AssertionDocument> otherAssertions)
	{
		static Builder builder()
		{
			return new Builder();
		}

		@Override
		public String toString()
		{
			return "responseTrusted=" + responseTrusted + ", authn="
					+ authnAssertions.stream().map(a -> a.getAssertion().getID()).toList() + ", other="
					+ otherAssertions.stream().map(a -> a.getAssertion().getID()).toList();
		}

		static class Builder
		{
			private boolean responseTrusted;
			private List<AssertionDocument> authnAssertions = List.of();
			private List<AssertionDocument> otherAssertions = List.of();

			Builder withResponseTrusted(boolean responseTrusted)
			{
				this.responseTrusted = responseTrusted;
				return this;
			}

			Builder withAuthnAssertions(List<AssertionDocument> authnAssertions)
			{
				this.authnAssertions = authnAssertions;
				return this;
			}

			Builder withOtherAssertions(List<AssertionDocument> otherAssertions)
			{
				this.otherAssertions = otherAssertions;
				return this;
			}

			SignatureCase build()
			{
				return new SignatureCase(responseTrusted, authnAssertions, otherAssertions);
			}
		}
	}
}
