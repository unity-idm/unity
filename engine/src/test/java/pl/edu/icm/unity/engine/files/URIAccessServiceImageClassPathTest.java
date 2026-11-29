/*
 * Copyright (c) 2026 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */

package pl.edu.icm.unity.engine.files;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import pl.edu.icm.unity.base.file.FileData;
import pl.edu.icm.unity.engine.api.PKIManagement;
import pl.edu.icm.unity.engine.api.config.UnityServerConfiguration;
import pl.edu.icm.unity.engine.api.files.URIAccessException;
import pl.edu.icm.unity.engine.api.files.URIAccessService;
import pl.edu.icm.unity.engine.api.files.URIHelper;
import pl.edu.icm.unity.store.api.FileDAO;

@ExtendWith(MockitoExtension.class)
class URIAccessServiceImageClassPathTest
{
	@Mock
	private UnityServerConfiguration conf;
	@Mock
	private FileDAO dao;
	@Mock
	private PKIManagement pkiMan;

	private URIAccessService uriService;

	@BeforeEach
	void init()
	{
		when(conf.getBooleanValue(eq(UnityServerConfiguration.RESTRICT_FILE_SYSTEM_ACCESS))).thenReturn(true);
		when(conf.getValue(eq(UnityServerConfiguration.DEFAULT_WEB_CONTENT_PATH))).thenReturn("target");
		uriService = new URIAccessServiceImpl(conf, dao, pkiMan);
	}

	@Test
	void shouldReadImageFromClassPathAssets() throws Exception
	{
		FileData image = uriService.readImageURI(URIHelper.parseURI("assets/img/test-logo.png"));

		assertThat(new String(image.getContents())).isEqualTo("test-logo-bytes");
		assertThat(image.getName()).isEqualTo("test-logo.png");
	}

	@ParameterizedTest
	@ValueSource(strings = { "unityServer.conf", "file:unityServer.conf", "file:pki.properties",
			"assets/../unityServer.conf", "file:assets/../../pom.xml" })
	void shouldNotReadClassPathResourceOutsideOfAssets(String uri)
	{
		assertThatThrownBy(() -> uriService.readImageURI(URIHelper.parseURI(uri)))
				.isInstanceOf(URIAccessException.class);
	}

	@ParameterizedTest
	@ValueSource(strings = { "assets/img/logo.png", "assets/./img/logo.png", "./assets/img/logo.png" })
	void shouldAcceptRelativePathInsideAssets(String path) throws IOException
	{
		String resource = URIAccessServiceImpl.toClassPathImageResource(path);

		assertThat(resource).isEqualTo("assets/img/logo.png");
	}

	@ParameterizedTest
	@ValueSource(strings = { "/assets/img/logo.png", "/etc/passwd", "../assets/img/logo.png",
			"assets/../etc/passwd", "assets", "assetsX/logo.png", "", "img/logo.png" })
	void shouldRejectPathOutsideOfAssets(String path)
	{
		assertThatThrownBy(() -> URIAccessServiceImpl.toClassPathImageResource(path))
				.isInstanceOf(IOException.class);
	}
}
