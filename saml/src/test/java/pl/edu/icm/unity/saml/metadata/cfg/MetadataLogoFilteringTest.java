/*
 * Copyright (c) 2026 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */

package pl.edu.icm.unity.saml.metadata.cfg;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigInteger;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import xmlbeans.org.oasis.saml2.metadata.extui.LogoType;
import xmlbeans.org.oasis.saml2.metadata.extui.UIInfoType;

class MetadataLogoFilteringTest
{
	@ParameterizedTest
	@ValueSource(strings = { "https://idp.example.com/logo.png", "http://idp.example.com/logo.png",
			"data:image/png;base64,AQID", "  https://idp.example.com/logo.png\n" })
	void shouldAcceptWebLogo(String uri)
	{
		assertThat(MetaToConfigConverterHelper.isAcceptedMetadataLogo(logo(uri, "en", 10))).isTrue();
	}

	@ParameterizedTest
	@ValueSource(strings = { "file:../../../etc/passwd", "file:/etc/passwd", "../conf/unityServer.conf",
			"unity.internal:logo", "javascript:alert(1)" })
	void shouldRejectLocalOrUnsupportedLogo(String uri)
	{
		assertThat(MetaToConfigConverterHelper.isAcceptedMetadataLogo(logo(uri, "en", 10))).isFalse();
	}

	@Test
	void shouldSkipFileLogoEvenWhenItIsTheLargest()
	{
		UIInfoType uiInfo = UIInfoType.Factory.newInstance();
		uiInfo.addNewLogo().set(logo("https://idp.example.com/small.png", "en", 10));
		uiInfo.addNewLogo().set(logo("file:/etc/passwd", "en", 100));

		Map<String, LogoType> logos = MetaToConfigConverterHelper.getLocalizedLogos(uiInfo);

		assertThat(logos).hasSize(1);
		assertThat(logos.get("en").getStringValue()).isEqualTo("https://idp.example.com/small.png");
	}

	private static LogoType logo(String uri, String lang, int height)
	{
		LogoType logo = LogoType.Factory.newInstance();
		logo.setStringValue(uri);
		logo.setLang(lang);
		logo.setHeight(BigInteger.valueOf(height));
		logo.setWidth(BigInteger.valueOf(height));
		return logo;
	}
}
