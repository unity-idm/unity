/*
 * Copyright (c) 2026 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */

package io.imunity.console.views.maintenance.audit_log;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import io.imunity.vaadin.endpoint.common.plugins.attributes.components.ConfirmationInfoFormatter;
import pl.edu.icm.unity.base.identity.Identity;
import pl.edu.icm.unity.base.identity.IdentityParam;
import pl.edu.icm.unity.engine.api.identity.IdentityTypeDefinition;
import pl.edu.icm.unity.engine.api.identity.IdentityTypeSupport;

class IdentityFormatterTest
{
	private static final String MARKUP = "<img src=x onerror=alert(1)>";
	private static final String ESCAPED_MARKUP = "&lt;img src=x onerror=alert(1)&gt;";

	private final IdentityTypeSupport idTypeSupport = mock(IdentityTypeSupport.class);
	private final IdentityTypeDefinition idType = mock(IdentityTypeDefinition.class);
	private final IdentityFormatter formatter = new IdentityFormatter(FormatterMessages.messageSource(),
			idTypeSupport, mock(ConfirmationInfoFormatter.class));

	@Test
	void shouldEscapeIdentityValue()
	{
		IdentityParam identity = new IdentityParam("userName", MARKUP);

		String formatted = formatter.toString(identity, idType);

		assertThat(formatted).isEqualTo("[userName] <b>" + ESCAPED_MARKUP + "</b>");
	}

	@Test
	void shouldEscapeRemoteIdpAndTranslationProfile()
	{
		IdentityParam identity = new IdentityParam("userName", "user", MARKUP, "profile\"&'");

		String formatted = formatter.toString(identity, idType);

		assertThat(formatted).isEqualTo("[userName] <b>user</b> from IdP: " + ESCAPED_MARKUP
				+ " profile: profile&quot;&amp;&#39;");
	}

	@Test
	void shouldEscapeValueOfStoredIdentity()
	{
		when(idTypeSupport.getTypeDefinition("userName")).thenReturn(idType);
		Identity identity = new Identity("userName", MARKUP, 1L, MARKUP);

		String formatted = formatter.toString(identity);

		assertThat(formatted).startsWith("[userName] <b>" + ESCAPED_MARKUP + "</b> created at ");
	}

	@Test
	void shouldKeepPlainValueUnchanged()
	{
		IdentityParam identity = new IdentityParam("email", "john.doe@example.com");

		String formatted = formatter.toString(identity, idType);

		assertThat(formatted).isEqualTo("[email] <b>john.doe@example.com</b>");
	}
}
