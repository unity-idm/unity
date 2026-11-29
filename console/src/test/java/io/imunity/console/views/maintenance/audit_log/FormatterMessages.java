/*
 * Copyright (c) 2026 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */

package io.imunity.console.views.maintenance.audit_log;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

import java.text.MessageFormat;
import java.util.Arrays;
import java.util.Map;

import pl.edu.icm.unity.base.message.MessageSource;

class FormatterMessages
{
	private static final Map<String, String> PATTERNS = Map.of(
			"IdentityFormatter.identityCore", "[{0}] <b>{1}</b>",
			"IdentityFormatter.remoteInfo", "from IdP: {0}",
			"IdentityFormatter.profileInfo", "profile: {0}",
			"IdentityFormatter.timestampsInfo", "created at {0} updated at {1}",
			"MembershipFormatter.groupCore", "<b>{0}</b>",
			"MembershipFormatter.remoteInfo", "from IdP: {0}",
			"MembershipFormatter.profileInfo", "profile: {0}");

	private FormatterMessages()
	{
	}

	static MessageSource messageSource()
	{
		MessageSource msg = mock(MessageSource.class);
		lenient().when(msg.getMessage(anyString(), any(Object[].class))).thenAnswer(invocation ->
		{
			Object[] arguments = invocation.getArguments();
			String pattern = PATTERNS.get((String) arguments[0]);
			return MessageFormat.format(pattern, Arrays.copyOfRange(arguments, 1, arguments.length));
		});
		return msg;
	}
}
