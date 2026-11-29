/*
 * Copyright (c) 2026 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */

package io.imunity.engine.api.mvel;

public class RestrictedMvelExpressionException extends RuntimeException
{
	RestrictedMvelExpressionException(String reason)
	{
		super(reason);
	}
}
