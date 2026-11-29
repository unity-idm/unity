/*
 * Copyright (c) 2021 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */
package io.imunity.vaadin.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import io.imunity.vaadin.auth.NavigationAccessControlInitializer.JsExpressionAfterSuccessLoginRedirectProvider;
import io.imunity.vaadin.auth.NavigationAccessControlInitializer.StringAfterSuccessLoginRedirectProvider;

class NavigationAccessControlInitializerTest
{
	@Test
	void shouldGenerateValidJsForLiteralRedirectWithoutSignInCtx()
	{
		// given
		StringAfterSuccessLoginRedirectProvider provider = new StringAfterSuccessLoginRedirectProvider(
			"/saml-idp/consent");

		// when
		String jsValue = provider.get(null);

		// then
		assertThat(jsValue).isEqualTo("\"/saml-idp/consent\"");
	}

	@Test
	void shouldGenerateValidJsForLiteralRedirectWithSignInCtx()
	{
		// given
		StringAfterSuccessLoginRedirectProvider provider = new StringAfterSuccessLoginRedirectProvider(
			"/saml-idp/consent");

		// when
		String jsValue = provider.get("abc-123");

		// then
		assertThat(jsValue).isEqualTo("\"/saml-idp/consent?signInId=abc-123\"");
	}

	@Test
	void shouldGenerateValidJsForDefaultInitializerWithoutSignInCtx()
	{
		// given
		JsExpressionAfterSuccessLoginRedirectProvider provider = new JsExpressionAfterSuccessLoginRedirectProvider();

		// when
		String jsValue = provider.get(null);

		// then
		assertThat(jsValue).isEqualTo("window.location.href");
	}

	@Test
	void shouldGenerateValidJsForDefaultInitializerWithSignInCtx()
	{
		// given
		JsExpressionAfterSuccessLoginRedirectProvider provider = new JsExpressionAfterSuccessLoginRedirectProvider();

		// when
		String jsValue = provider.get("abc-123");

		// then
		assertThat(jsValue).isEqualTo("window.location.href + \"?signInId=abc-123\"");
	}

	@Test
	void shouldEncodeSignInCtxInLiteralRedirect()
	{
		// given
		StringAfterSuccessLoginRedirectProvider provider = new StringAfterSuccessLoginRedirectProvider(
			"/saml-idp/consent");

		// when
		String jsValue = provider.get("\"</script><img src=x onerror=alert(1)>");

		// then
		assertThat(jsValue).isEqualTo(
			"\"/saml-idp/consent?signInId=%22%3C%2Fscript%3E%3Cimg+src%3Dx+onerror%3Dalert%281%29%3E\"");
	}

	@Test
	void shouldEncodeSignInCtxInDefaultInitializer()
	{
		// given
		JsExpressionAfterSuccessLoginRedirectProvider provider = new JsExpressionAfterSuccessLoginRedirectProvider();

		// when
		String jsValue = provider.get("\";alert(1)//");

		// then
		assertThat(jsValue).isEqualTo("window.location.href + \"?signInId=%22%3Balert%281%29%2F%2F\"");
	}

	@Test
	void shouldEncodeConfiguredRedirectUrlAsJsLiteral()
	{
		// given
		StringAfterSuccessLoginRedirectProvider provider = new StringAfterSuccessLoginRedirectProvider(
			"/consent\"</script>");

		// when
		String jsValue = provider.get(null);

		// then
		assertThat(jsValue).isEqualTo("\"/consent\\\"\\u003c/script\\u003e\"");
	}
}
