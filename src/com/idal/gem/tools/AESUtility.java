/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.tools;

import java.io.UnsupportedEncodingException;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.idal.gem.constants.LiteralConstants;
import com.idal.gem.exception.SystemException;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class AESUtility {
	private static final Logger logger = LogManager.getLogger(AESUtility.class.getName());

	private AESUtility() {
		/* Private Constructor will prevent the instantiation of this class directly */
	}
	
	private static final String FMT_SECRET_KEY = ConfigReader.getProperty(WorkflowConstants.FMT_SECRET_KEY);
	private static final String CONTRACT_DOWNLOAD_SECRET_KEY = ConfigReader.getProperty(LiteralConstants.CONTRACT_DOWNLOAD_SECRET_KEY);

	public static String doEncrypt(String pStringToEncrypt, String pSecret) throws SystemException {
		try {
			SecretKey secretKey = setKey(pSecret);
			Cipher lCipher = Cipher.getInstance(WorkflowConstants.AES_CIPHER);
			lCipher.init(Cipher.ENCRYPT_MODE, secretKey);
			String lEncryptedString = Base64.getEncoder().encodeToString(lCipher.doFinal(pStringToEncrypt.getBytes("UTF-8")));
			String lDecryptedString = doDecrypt(lEncryptedString, pSecret);
			if(lDecryptedString.equalsIgnoreCase(pStringToEncrypt)) {
				return lEncryptedString;
			} else {
				throw new SystemException("Error while encryption");
			}
		} catch (Exception e) {
			logger.fatal("Exception in doEncrypt : ", e);
			throw new SystemException("Error while encryption");
		}
	}

	public static String doDecrypt(String pStringToDecrypt, String pSecret) throws SystemException {
		try {
			SecretKey secretKey = setKey(pSecret);
			Cipher lCipher = Cipher.getInstance(WorkflowConstants.AES_CIPHER);
			lCipher.init(Cipher.DECRYPT_MODE, secretKey);
			return new String(lCipher.doFinal(Base64.getDecoder().decode(pStringToDecrypt)));
		} catch (Exception e) {
			try {
				if(FMT_SECRET_KEY.equals(pSecret)) {
					pSecret = CONTRACT_DOWNLOAD_SECRET_KEY;
				}else {
					pSecret = FMT_SECRET_KEY;
				}
				SecretKey secretKey = setKey(pSecret);
				Cipher lCipherErr = Cipher.getInstance(WorkflowConstants.AES_CIPHER);
				lCipherErr.init(Cipher.DECRYPT_MODE, secretKey);
				return new String(lCipherErr.doFinal(Base64.getDecoder().decode(pStringToDecrypt)));
			} catch (Exception e1) {
				logger.fatal("Exception in doDecrypt : ", e1);
				throw new SystemException("Error while decrypting");
			}
		}
	}
	
	public static String doDecrypt(String pStringToDecrypt, SecretKey secretKey) throws SystemException {
		try {
			Cipher lCipher = Cipher.getInstance(WorkflowConstants.AES_CIPHER);
			lCipher.init(Cipher.DECRYPT_MODE, secretKey);
			return new String(lCipher.doFinal(Base64.getDecoder().decode(pStringToDecrypt)));
		} catch (Exception e) {
			logger.fatal("Exception in doDecrypt : ", e);
			throw new SystemException("Error while decrypting");
		}
	}

	public static SecretKey setKey(String pKey) throws SystemException {
		MessageDigest messageDigest = null;
		try {
			byte[] key = pKey.getBytes("UTF-8");
			messageDigest = MessageDigest.getInstance("SHA-1");
			key = messageDigest.digest(key);
			key = Arrays.copyOf(key, 16);
			return new SecretKeySpec(key, "AES");
		} catch (NoSuchAlgorithmException | UnsupportedEncodingException e) {
			logger.fatal("Exception in setKey : ", e);
			throw new SystemException("Error while creating secret key");
		}
	}

	public static String eSignDecryption(String encryptedText, String key)
			throws UnsupportedEncodingException, NoSuchAlgorithmException, NoSuchPaddingException, InvalidKeyException,
			IllegalBlockSizeException, BadPaddingException {
		SecretKey aeskey = new SecretKeySpec(key.getBytes("UTF-8"), "AES");
		Cipher cipher = Cipher.getInstance(WorkflowConstants.AES_CIPHER);
		cipher.init(Cipher.DECRYPT_MODE, aeskey);
		final byte[] decodedString = Base64.getDecoder().decode(encryptedText);
		return new String(cipher.doFinal(decodedString), "UTF-8");
	}
}
