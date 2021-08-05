/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.polaris.tools;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 * 
 * This class acts as an encoder / decoder that can be used to convert an integer into a Alpha number PNR sequence. This
 * uses a Base 62 encoding logic that will provide support for large number of unique values.
 */
public final class PNREncoder
{
	private static final String ENCODE_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz1234567890";
	private static final int ENCODE_LENGTH = ENCODE_CHARS.length();

	/**
	 * This constant can be modified by the end application to specify the minimum number of characters required in the
	 * PNR
	 */
	public static int MinimumLength = 6;

	/**
	 * Making the constructor private to avoid any instantiation of this class
	 */
	private PNREncoder()
	{
		// Nothing to do here
	}

	/**
	 * Does the actual encoding of the given value. Ensures that the encoded value is atleast MinimumLength long
	 * 
	 * @param aValue The value to be encoded
	 * @return The encoded value
	 */
	public static String encode(long aValue)
	{
		StringBuilder builder = new StringBuilder();
		long portion = aValue;
		long remainder;

		while (portion > 0)
		{
			remainder = portion % ENCODE_LENGTH;
			portion = portion / ENCODE_LENGTH;
			builder.insert(0, ENCODE_CHARS.charAt((int) remainder));
		}

		// Check for the Min chars.
		if (MinimumLength > 0 && builder.length() < MinimumLength)
		{
			char prefix = ENCODE_CHARS.charAt(0);
			while (builder.length() < MinimumLength)
				builder.insert(0, prefix);
		}

		return builder.toString();
	}

	/**
	 * Does the decoding of the given value.
	 * 
	 * @param encodedValue The value to be decoded
	 * @return The numeric representation in Base 10 format.
	 */
	public static long decode(String encodedValue)
	{
		int numChars = encodedValue.length();
		long retVal = 0;
		int currVal;
		for (int i = 0; i < numChars; i++)
		{
			currVal = ENCODE_CHARS.indexOf(encodedValue.charAt(i));
			retVal += currVal * (long) Math.pow(ENCODE_LENGTH, numChars - 1 - i);
		}
		return retVal;
	}
}
