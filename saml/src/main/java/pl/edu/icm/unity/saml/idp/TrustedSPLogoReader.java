/*
 * Copyright (c) 2026 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */

package pl.edu.icm.unity.saml.idp;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;

import org.apache.logging.log4j.Logger;

import pl.edu.icm.unity.base.utils.Log;
import pl.edu.icm.unity.engine.api.config.UnityServerConfiguration;
import pl.edu.icm.unity.engine.api.files.SsrfProtection;
import pl.edu.icm.unity.engine.api.files.SsrfProtection.BlockedDestinationException;
import pl.edu.icm.unity.engine.api.files.URIAccessException;
import pl.edu.icm.unity.engine.api.files.URIAccessService;
import pl.edu.icm.unity.engine.api.files.URIHelper;

/**
 * Reads logos of trusted SAML service providers. Logos configured by the administrator are read as before.
 * Logos published in remote SP metadata are untrusted: only data and http(s) URIs are accepted, and remote
 * ones are fetched with the protection against internal destinations and with a size limit.
 */
class TrustedSPLogoReader
{
	private static final Logger log = Log.getLogger(Log.U_SERVER_SAML, TrustedSPLogoReader.class);

	private final URIAccessService uriAccessService;
	private final boolean restrictInternalDestinations;
	private final Duration connectionTimeout;
	private final Duration socketReadTimeout;
	private final long maxSizeBytes;

	TrustedSPLogoReader(URIAccessService uriAccessService, UnityServerConfiguration conf,
			boolean restrictInternalDestinations)
	{
		this.uriAccessService = uriAccessService;
		this.restrictInternalDestinations = restrictInternalDestinations;
		this.connectionTimeout = Duration.ofMillis(
				conf.getIntValue(UnityServerConfiguration.BULK_FILES_CONNECTION_TIMEOUT));
		this.socketReadTimeout = Duration.ofMillis(conf.getIntValue(UnityServerConfiguration.BULK_FILES_DOWNLOAD_TIMEOUT));
		this.maxSizeBytes = conf.getIntValue(UnityServerConfiguration.BULK_FILES_MAX_SIZE);
	}

	byte[] read(TrustedServiceProvider serviceProvider, String logoUri)
	{
		try
		{
			URI uri = URI.create(logoUri);
			return serviceProvider.fromMetadata ? readUntrusted(uri) : uriAccessService.readURI(uri).getContents();
		} catch (BlockedDestinationException e)
		{
			log.warn("Logo of SAML service provider {} was not read: {}", serviceProvider.entityId, e.getMessage());
			return null;
		} catch (URIAccessException | IllegalArgumentException | IOException e)
		{
			log.trace("Can not read logo URI", e);
			return null;
		}
	}

	private byte[] readUntrusted(URI uri) throws IOException
	{
		if (!URIHelper.isWebReady(uri))
			throw new IOException("Logo URI from metadata with unsupported scheme: " + uri);
		if ("data".equals(uri.getScheme()))
			return uriAccessService.readURI(uri).getContents();
		if (restrictInternalDestinations)
			SsrfProtection.assertNoInternalDestination(uri);
		return uriAccessService.readURL(uri, null, connectionTimeout, socketReadTimeout, 0, maxSizeBytes)
				.getContents();
	}
}
