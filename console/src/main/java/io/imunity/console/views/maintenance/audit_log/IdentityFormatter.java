/*
 * Copyright (c) 2015 ICM Uniwersytet Warszawski All rights reserved.
 * See LICENCE.txt file for licensing information.
 */
package io.imunity.console.views.maintenance.audit_log;

import com.google.common.html.HtmlEscapers;

import io.imunity.vaadin.endpoint.common.plugins.attributes.components.ConfirmationInfoFormatter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import pl.edu.icm.unity.base.identity.Identity;
import pl.edu.icm.unity.base.identity.IdentityParam;
import pl.edu.icm.unity.base.message.MessageSource;
import pl.edu.icm.unity.engine.api.identity.IdentityTypeDefinition;
import pl.edu.icm.unity.engine.api.identity.IdentityTypeSupport;

@Component
public class IdentityFormatter
{
	private final MessageSource msg;
	private final IdentityTypeSupport idTypeSupport;
	private final ConfirmationInfoFormatter confirmationInfoFormatter;

	@Autowired
	IdentityFormatter(MessageSource msg, IdentityTypeSupport idTypeSupport,
			ConfirmationInfoFormatter confirmationInfoFormatter)
	{
		this.msg = msg;
		this.idTypeSupport = idTypeSupport;
		this.confirmationInfoFormatter = confirmationInfoFormatter;
	}
	
	public String toString(Identity id)
	{
		StringBuilder sb = new StringBuilder();
		IdentityTypeDefinition typeDefinition = idTypeSupport.getTypeDefinition(id.getTypeId());
		boolean verifiable = typeDefinition.isEmailVerifiable();
		sb.append(toStringSimple(id.getValue(), id, verifiable));
		if (id.getCreationTs() != null && id.getUpdateTs() != null)
		{
			sb.append(" ");
			sb.append(msg.getMessage("IdentityFormatter.timestampsInfo", 
					id.getCreationTs(), id.getUpdateTs()));
		}
		return sb.toString();
	}
	
	public String toString(IdentityParam id, IdentityTypeDefinition idType)
	{
		return toStringSimple(id.getValue(), id, idType.isEmailVerifiable());
	}


	private String toStringSimple(String coreValue, IdentityParam id, boolean verifiable)
	{
		StringBuilder sb = new StringBuilder();
		sb.append(msg.getMessage("IdentityFormatter.identityCore", escaped(id.getTypeId()), escaped(coreValue)));
		if (verifiable)
			sb.append(confirmationInfoFormatter.getConfirmationStatusString(id.getConfirmationInfo()));
		sb.append(getRemoteInfoString(id));
		return sb.toString();
	}
	
	private String getRemoteInfoString(IdentityParam id)
	{
		StringBuilder rep = new StringBuilder();
		if (!id.isLocal())
		{
			rep.append(" ");
			rep.append(msg.getMessage("IdentityFormatter.remoteInfo", escaped(id.getRemoteIdp())));
			if (id.getTranslationProfile() != null)
			{
				rep.append(" ");
				rep.append(msg.getMessage("IdentityFormatter.profileInfo", escaped(id.getTranslationProfile())));
			}
		}
		return rep.toString();
	}

	private static String escaped(String value)
	{
		return value == null ? null : HtmlEscapers.htmlEscaper().escape(value);
	}
}
