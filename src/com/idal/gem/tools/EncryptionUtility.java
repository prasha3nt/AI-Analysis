/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.tools;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Random;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.exception.SystemException;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class EncryptionUtility {
	private static final Logger logger = LogManager.getLogger(EncryptionUtility.class.getName());

	public static String checksum(String inputString) throws Exception {
		return EncryptionUtility.generateSHA256(inputString);
	}

	public static void main(String[] args) {
		try {
			String inputString = "511687729894547:Test231:511687729894545:bill123:1000:asjdhjefefev12vr3213sd";

			System.out.println("Input String: " + inputString);

			String md5Hash = EncryptionUtility.generateMD5(inputString);
			System.out.println("MD5 Hash: " + md5Hash);

			String sha1Hash = EncryptionUtility.generateSHA1(inputString);
			System.out.println("SHA-1 Hash: " + sha1Hash);

			String sha256Hash = EncryptionUtility.generateSHA256(inputString);
			System.out.println("SHA-256 Hash: " + sha256Hash);

			validateChecksum(null);
		} catch (Exception ex) {
			ex.printStackTrace();
		}
	}

	public static SystemException validateChecksum(JSONObject lPaymentJson) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in validateChecksum :: lPaymentJson :: " + lPaymentJson);
		}
		SystemException systemExceptionObj = new SystemException("200", "");
		// set as sequence
		String paymentType = "PAYMENT_MODE";
		String requestType = LiteralConstants.REQUEST_TYPE;
		String clientId = LiteralConstants.CLIENT_ID;
		String timeStamp = LiteralConstants.TIMESTAMP;
		String userId = "USER_ID";
		String gemUid = "GEM_UID";
		String pChecksum = "9871a0a1f6402120a09adbe9ca80950942cd3da7179f2858f6ece0ba4c533cb6";

		StringBuffer sb = new StringBuffer();
		sb.append(paymentType);
		sb.append(requestType);
		sb.append(clientId);
		sb.append(timeStamp);
		sb.append(userId);
		sb.append(gemUid);
		try {
			String checksum = EncryptionUtility.checksum(sb.toString());
			boolean check = checksum.equalsIgnoreCase(pChecksum);
			logger.debug(check);
			if (!check) {
				SystemException systemExceptionStatus = new SystemException("451", new Throwable());
				systemExceptionObj.addException(systemExceptionStatus);
			}
		} catch (Exception e) {
			logger.debug("validateChecksum exeception :: Exception :: " + e);
			SystemException systemExceptionStatus = new SystemException("452", new Throwable());
			systemExceptionObj.addException(systemExceptionStatus);
		}

		if (logger.isDebugEnabled()) {
			logger.debug("leaving validateChecksum ");
		}
		return systemExceptionObj;

	}

	public static String generateMD5(String message) throws Exception {
		return hashString(message, "MD5");
	}

	public static String generateSHA1(String message) throws Exception {
		return hashString(message, "SHA-1");
	}

	public static String generateSHA256(String message) throws Exception {
		return hashString(message, "SHA-256");
	}

	private static String hashString(String message, String algorithm) throws Exception {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in hashString :: message :: " + message + ":algorithm:" + algorithm);
		}
		try {
			MessageDigest digest = MessageDigest.getInstance(algorithm);
			byte[] hashedBytes = digest.digest(message.getBytes("UTF-8"));
			if (logger.isDebugEnabled()) {
				logger.debug("leaving hashString ");
			}
			System.out.println("hashedBytes:: "+hashedBytes);
			return convertByteArrayToHexString(hashedBytes);
		} catch (NoSuchAlgorithmException | UnsupportedEncodingException ex) {
			throw new Exception("Could not generate hash from String");
		}
	}

	private static String convertByteArrayToHexString(byte[] arrayBytes) {
		if (logger.isDebugEnabled()) {
			logger.debug("Entering in convertByteArrayToHexString :: arrayBytes :: " + arrayBytes);
		}
		StringBuffer stringBuffer = new StringBuffer();
		for (int i = 0; i < arrayBytes.length; i++) {
			stringBuffer.append(Integer.toString((arrayBytes[i] & 0xff) + 0x100, 16).substring(1));
		}
		if (logger.isDebugEnabled()) {
			logger.debug("leaving convertByteArrayToHexString :: stringBuffer::" + stringBuffer.toString());
		}
		return stringBuffer.toString();
	}

	public static String removeSpecialChar(String message) {
		if (message != null) {
			message = message.replace("-", " ");
			message = message.replace("&#x29;", " ");
			message = message.replace("&#x28;", " ");
			message = message.replace("&#X29;", " ");
			message = message.replace("&#X28;", " ");
			message = message.replace("&#039;", " ");
			message = message.replace("&amp;", " ");
			message = message.replace("&", LiteralConstants.AND);
			message = message.replace("(", " ");
			message = message.replace(")", "");
			message = message.replace(".", "");
			message = message.replace("[", " ");
			message = message.replace("]", " ");
			message = message.replace("{", " ");
			message = message.replace("}", " ");
			message = message.replace(",", " ");
			message = message.replace("@", " ");
			message = message.replace("@", " ");
			message = message.replace(";", "");
			message = message.replace("/", "");
			message = message.replace("\\/", "");
			message = message.replace("PRIVATE", "PVT");
			message = message.replace("LIMITED", "LTD");
		}
		return message;
	}

	public static String randomStr(String startStr) throws NoSuchAlgorithmException {
		char[] characters = "abcdefghijklmnopqrstuvwxyz0123456789".toCharArray();
		final int lenth = characters.length - 1;
		Random r = SecureRandom.getInstanceStrong();
		String str = startStr;
		for (int i = 0; i < 50; i++) {
			int nextInt = r.nextInt(lenth);
			str = str + characters[nextInt];
		}
		return str;
	}

	public static String doBase64Encode(String pStringToEncode) {
		String lEncodedString = null;
		try {
			if (StringUtils.isNotBlank(pStringToEncode)) {
				lEncodedString = new String(Base64.getEncoder().encode(pStringToEncode.getBytes(LiteralConstants.UTF8)));
			}
		} catch (UnsupportedEncodingException e) {
			logger.fatal("Exception in doBase64Encode : ", e);
		}
		return lEncodedString;
	}

	public static String doBase64Decode(String pStringToDecode) {
		String lDecodedString = null;
		try {
			if (StringUtils.isNotBlank(pStringToDecode)) {
				lDecodedString = new String(Base64.getDecoder().decode(pStringToDecode.getBytes(LiteralConstants.UTF8)));
			}
		} catch (UnsupportedEncodingException e) {
			logger.fatal("Exception in doBase64Decode : ", e);
		}
		return lDecodedString;
	}

	public static String paymentCheckSumLogic(String pCheckSumInputString) throws Exception {
		String sha256Hash = generateSHA256(pCheckSumInputString);
		return sha256Hash;
	}
	
	public static String getSha256HashFromFilePath(String filePath) throws Exception {

		if (logger.isDebugEnabled()) {
			logger.debug("Enter method getSha256HashFromFilePath :: %s" + filePath);
		}
		byte[] hash = null;
		StringBuilder builderInvoice = new StringBuilder();
		String lHexDecimalString = "";
		MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
        hash = sha256.digest(getByteData(filePath));
        for (byte b : hash) {
        	builderInvoice.append(String.format("%02x", b));
        }
        String outputFilePathHash = builderInvoice.toString();
        if (logger.isDebugEnabled()) {
			logger.debug("SHA256 Hash after getting hash of pdf file :: %s " + outputFilePathHash);
		}
        byte[] outputSHA256HexString = outputFilePathHash.getBytes();
        lHexDecimalString = EncryptionUtility.doBase64Encode(outputFilePathHash);
        if (logger.isDebugEnabled()) {
			logger.debug("After doing Base64 Encoding of the hash :: %s " + lHexDecimalString);
		}
		
		return lHexDecimalString;
	}
	
	private static byte[] getByteData(String filePath) {
		try {
		    Path path = Paths.get(filePath);
		    return Files.readAllBytes(path);
		} catch (Exception e) {
		    e.printStackTrace();
		    return null;
		}
		}
}