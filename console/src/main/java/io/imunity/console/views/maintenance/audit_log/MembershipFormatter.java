/*
 * Copyright (c) 2015 ICM Uniwersytet Warszawski All rights reserved.
 * See LICENCE.txt file for licensing information.
 */
package io.imunity.console.views.maintenance.audit_log;

import com.google.common.html.HtmlEscapers;

import pl.edu.icm.unity.base.group.GroupMembership;
import pl.edu.icm.unity.base.message.MessageSource;

public class MembershipFormatter
{
	public static String toString(MessageSource msg, GroupMembership membership)
	{
		StringBuilder sb = new StringBuilder();
		sb.append(msg.getMessage("MembershipFormatter.groupCore", escaped(membership.getGroup())));
		sb.append(getRemoteInfoString(msg, membership));
		if (membership.getCreationTs() != null)
		{
			sb.append(" ");
			sb.append(msg.getMessage("MembershipFormatter.timestampInfo", 
					membership.getCreationTs()));
		}
		return sb.toString();
	}
	
	private static String getRemoteInfoString(MessageSource msg, GroupMembership membership)
	{
		StringBuilder rep = new StringBuilder();
		if (membership.getRemoteIdp() != null)
		{
			rep.append(" ");
			rep.append(msg.getMessage("MembershipFormatter.remoteInfo", escaped(membership.getRemoteIdp())));
			if (membership.getTranslationProfile() != null)
			{
				rep.append(" ");
				rep.append(msg.getMessage("MembershipFormatter.profileInfo",
						escaped(membership.getTranslationProfile())));
			}
		}
		return rep.toString();
	}

	private static String escaped(String value)
	{
		return value == null ? null : HtmlEscapers.htmlEscaper().escape(value);
	}
}
