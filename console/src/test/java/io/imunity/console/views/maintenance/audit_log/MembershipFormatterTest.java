/*
 * Copyright (c) 2026 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */

package io.imunity.console.views.maintenance.audit_log;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import pl.edu.icm.unity.base.group.GroupMembership;

class MembershipFormatterTest
{
	@Test
	void shouldEscapeGroupRemoteIdpAndTranslationProfile()
	{
		GroupMembership membership = new GroupMembership("/<b>group</b>", 1L, null, "<i>profile</i>",
				"<img src=x onerror=alert(1)>");

		String formatted = MembershipFormatter.toString(FormatterMessages.messageSource(), membership);

		assertThat(formatted).isEqualTo("<b>/&lt;b&gt;group&lt;/b&gt;</b>"
				+ " from IdP: &lt;img src=x onerror=alert(1)&gt;"
				+ " profile: &lt;i&gt;profile&lt;/i&gt;");
	}

	@Test
	void shouldKeepPlainGroupUnchanged()
	{
		GroupMembership membership = new GroupMembership("/staff", 1L, null);

		String formatted = MembershipFormatter.toString(FormatterMessages.messageSource(), membership);

		assertThat(formatted).isEqualTo("<b>/staff</b>");
	}
}
