/*
 * Copyright (c) 2026 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */

package pl.edu.icm.unity.saml.idp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.util.Date;

import org.junit.jupiter.api.Test;

import pl.edu.icm.unity.base.file.FileData;
import pl.edu.icm.unity.engine.api.config.UnityServerConfiguration;
import pl.edu.icm.unity.engine.api.files.RemoteFileData;
import pl.edu.icm.unity.engine.api.files.URIAccessService;

class TrustedSPLogoReaderTest
{
	private static final byte[] LOGO = { 1, 2, 3 };

	private final URIAccessService uriAccessService = mock(URIAccessService.class);
	private final UnityServerConfiguration conf = mock(UnityServerConfiguration.class);

	@Test
	void shouldNotReadFileLogoOfMetadataServiceProvider()
	{
		TrustedSPLogoReader reader = new TrustedSPLogoReader(uriAccessService, conf, true);

		byte[] logo = reader.read(serviceProvider(true), "file:../../../etc/passwd");

		assertThat(logo).isNull();
		verifyNoInteractions(uriAccessService);
	}

	@Test
	void shouldNotFetchInternalDestinationOfMetadataServiceProvider()
	{
		TrustedSPLogoReader reader = new TrustedSPLogoReader(uriAccessService, conf, true);

		byte[] logo = reader.read(serviceProvider(true), "http://127.0.0.1:8080/logo.png");

		assertThat(logo).isNull();
		verifyNoInteractions(uriAccessService);
	}

	@Test
	void shouldFetchRemoteLogoOfMetadataServiceProviderWithSizeLimit()
	{
		when(conf.getIntValue(UnityServerConfiguration.BULK_FILES_MAX_SIZE)).thenReturn(1000);
		when(uriAccessService.readURL(eq(URI.create("https://sp.example.com/logo.png")), any(), any(), any(),
				anyInt(), eq(1000L))).thenReturn(new RemoteFileData("logo", LOGO, new Date(), "image/png"));
		TrustedSPLogoReader reader = new TrustedSPLogoReader(uriAccessService, conf, false);

		byte[] logo = reader.read(serviceProvider(true), "https://sp.example.com/logo.png");

		assertThat(logo).isEqualTo(LOGO);
		verify(uriAccessService, never()).readURI(any());
	}

	@Test
	void shouldReadDataLogoOfMetadataServiceProvider()
	{
		URI dataUri = URI.create("data:image/png;base64,AQID");
		when(uriAccessService.readURI(dataUri)).thenReturn(new FileData("", LOGO, new Date()));
		TrustedSPLogoReader reader = new TrustedSPLogoReader(uriAccessService, conf, true);

		byte[] logo = reader.read(serviceProvider(true), dataUri.toString());

		assertThat(logo).isEqualTo(LOGO);
	}

	@Test
	void shouldReadFileLogoOfAdministratorConfiguredServiceProvider()
	{
		URI fileUri = URI.create("file:/opt/logos/sp.png");
		when(uriAccessService.readURI(fileUri)).thenReturn(new FileData("sp.png", LOGO, new Date()));
		TrustedSPLogoReader reader = new TrustedSPLogoReader(uriAccessService, conf, true);

		byte[] logo = reader.read(serviceProvider(false), fileUri.toString());

		assertThat(logo).isEqualTo(LOGO);
		verify(uriAccessService, never()).readURL(any(), any(), any(), any(), anyInt(), anyLong());
	}

	private static TrustedServiceProvider serviceProvider(boolean fromMetadata)
	{
		return TrustedServiceProvider.builder()
				.withEntityId("https://sp.example.com")
				.withFromMetadata(fromMetadata)
				.build();
	}
}
