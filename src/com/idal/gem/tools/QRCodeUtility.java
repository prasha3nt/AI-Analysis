/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.tools;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Hashtable;

import javax.imageio.ImageIO;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class QRCodeUtility {
	private static final Logger logger = LogManager.getLogger(QRCodeUtility.class.getName());

	/**
	 * 
	 * @param pQRFile
	 * @param pQRCodeContent
	 * @param pQRCodeSize
	 * @param pQRCodeFileType
	 * @throws WriterException
	 * @throws IOException
	 */
	public static void createQRImage(File pQRFile, String pQRCodeContent, int pQRCodeSize, String pQRCodeFileType)
			throws WriterException, IOException {
		if (logger.isDebugEnabled())
			logger.debug("Entering in createQRImage : pQRCodeContent : " + pQRCodeContent);

		// Create the ByteMatrix for the QRCode that encodes the given String
		Hashtable<EncodeHintType, Object> lHintMap = new Hashtable<>();
		lHintMap.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.L);
		lHintMap.put(EncodeHintType.MARGIN, 1);
		QRCodeWriter lQRCodeWriter = new QRCodeWriter();
		BitMatrix lByteMatrix = lQRCodeWriter.encode(pQRCodeContent, BarcodeFormat.QR_CODE, pQRCodeSize, pQRCodeSize,
				lHintMap);
		// Make the BufferedImage that are to hold the QRCode
		int lMatrixWidth = lByteMatrix.getWidth();
		BufferedImage lBufferedImage = new BufferedImage(lMatrixWidth, lMatrixWidth, BufferedImage.TYPE_INT_RGB);
		lBufferedImage.createGraphics();
		Graphics2D lGraphics = (Graphics2D) lBufferedImage.getGraphics();
		lGraphics.setColor(Color.WHITE);
		lGraphics.fillRect(0, 0, lMatrixWidth, lMatrixWidth);
		// Paint and save the image using the ByteMatrix
		lGraphics.setColor(Color.BLACK);
		for (int i = 0; i < lMatrixWidth; i++) {
			for (int j = 0; j < lMatrixWidth; j++) {
				if (lByteMatrix.get(i, j)) {
					lGraphics.fillRect(i, j, 1, 1);
				}
			}
		}
		// Write the QRCode image
		ImageIO.write(lBufferedImage, pQRCodeFileType, pQRFile);
	}
}
