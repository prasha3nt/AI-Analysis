/*
 * Copyright (c) Intellect Design Arena.
 * Government E MarketPlace (GeM) - Managed Service Partner (MSP)
 * All rights reserved.
 *
 * No parts of this source code can be reproduced without written consent from
 * Intellect Design Arena.
 */
package com.idal.gem.entities;

import java.util.Date;

import com.google.gson.annotations.SerializedName;

/**
 * 
 * @author amit1.k
 * @since 1.0
 * @version 1.0
 *
 */
public class Document {

	@SerializedName("iframe_url")
	private String iframeUrl;
	@SerializedName("created_at")
	private Date createdAt;
	@SerializedName("type")
	private String type;
	@SerializedName("display_name")
	private String displayName;
	@SerializedName("url")
	private String url;
	@SerializedName("original_contract_url")
	private String originalContractUrl;

	public String getIframeUrl() {
		return iframeUrl;
	}

	public void setIframeUrl(String iframeUrl) {
		this.iframeUrl = iframeUrl;
	}

	public Date getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Date createdAt) {
		this.createdAt = createdAt;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public String getDisplayName() {
		return displayName;
	}

	public void setDisplayName(String displayName) {
		this.displayName = displayName;
	}

	public String getUrl() {
		return url;
	}

	public void setUrl(String url) {
		this.url = url;
	}

	public String getOriginalContractUrl() {
		return originalContractUrl;
	}

	public void setOriginalContractUrl(String originalContractUrl) {
		this.originalContractUrl = originalContractUrl;
	}

	@Override
	public String toString() {
		return "Document [iframeUrl=" + iframeUrl + ", createdAt=" + createdAt + ", type=" + type + ", displayName="
				+ displayName + ", url=" + url + ", originalContractUrl=" + originalContractUrl + "]";
	}
}
