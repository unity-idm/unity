/*
 * Copyright (c) 2026 Bixbit - Krzysztof Benedyczak. All rights reserved.
 * See LICENCE.txt file for licensing information.
 */

package io.imunity.vaadin.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class JavaScriptStringLiteralTest
{
	@ParameterizedTest
	@MethodSource("literalCases")
	void shouldEncodeValueAsScriptSafeLiteral(LiteralCase literalCase)
	{
		String literal = JavaScriptStringLiteral.of(literalCase.value());

		assertThat(literal).isEqualTo(literalCase.expectedLiteral());
	}

	private static Stream<LiteralCase> literalCases()
	{
		return Stream.of(
				LiteralCase.builder().withValue(null).withExpectedLiteral("null").build(),
				LiteralCase.builder().withValue("").withExpectedLiteral("\"\"").build(),
				LiteralCase.builder().withValue("pwd.local").withExpectedLiteral("\"pwd.local\"").build(),
				LiteralCase.builder().withValue("a\"b\\c").withExpectedLiteral("\"a\\\"b\\\\c\"").build(),
				LiteralCase.builder().withValue("</script><img onerror=alert(1)>")
						.withExpectedLiteral("\"\\u003c/script\\u003e\\u003cimg onerror=alert(1)\\u003e\"").build(),
				LiteralCase.builder().withValue("a&b'c").withExpectedLiteral("\"a\\u0026b\\u0027c\"").build(),
				LiteralCase.builder().withValue("line\nbreak\u2028sep\u2029")
						.withExpectedLiteral("\"line\\u000abreak\\u2028sep\\u2029\"").build(),
				LiteralCase.builder().withValue("zażółć").withExpectedLiteral("\"zażółć\"").build());
	}

	record LiteralCase(String value, String expectedLiteral)
	{
		static Builder builder()
		{
			return new Builder();
		}

		@Override
		public String toString()
		{
			return String.valueOf(value);
		}

		static class Builder
		{
			private String value;
			private String expectedLiteral;

			Builder withValue(String value)
			{
				this.value = value;
				return this;
			}

			Builder withExpectedLiteral(String expectedLiteral)
			{
				this.expectedLiteral = expectedLiteral;
				return this;
			}

			LiteralCase build()
			{
				return new LiteralCase(value, expectedLiteral);
			}
		}
	}
}
