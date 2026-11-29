/*
 * Copyright (c) 2026 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */

package io.imunity.vaadin.auth;

/**
 * Encodes a value as a double-quoted JavaScript string literal which is safe to embed in an inline HTML
 * script element: besides quotes, backslashes and control characters, also HTML-significant characters
 * and line separators are written as unicode escapes, so the value can not terminate the script element.
 */
class JavaScriptStringLiteral
{
	private static final String UNSAFE_PRINTABLE_CHARACTERS = "<>&'  ";

	private JavaScriptStringLiteral()
	{
	}

	static String of(String value)
	{
		if (value == null)
			return "null";
		StringBuilder literal = new StringBuilder(value.length() + 2);
		literal.append('"');
		for (int i = 0; i < value.length(); i++)
			appendEncoded(literal, value.charAt(i));
		literal.append('"');
		return literal.toString();
	}

	private static void appendEncoded(StringBuilder literal, char character)
	{
		if (character == '"')
			literal.append("\\\"");
		else if (character == '\\')
			literal.append("\\\\");
		else if (character < 0x20 || UNSAFE_PRINTABLE_CHARACTERS.indexOf(character) >= 0)
			literal.append(String.format("\\u%04x", (int) character));
		else
			literal.append(character);
	}
}
