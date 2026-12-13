package com.fumbbl.ffb.server.util;

import com.fumbbl.ffb.util.StringTool;

import org.apache.http.HttpEntity;
import org.apache.http.NameValuePair;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.methods.HttpRequestBase;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.FileEntity;
import org.apache.http.entity.mime.MultipartEntityBuilder;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.util.EntityUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * @author Kalimar
 */
public class UtilServerHttpClient {

	public static final int CONNECTION_TIMEOUT = 10000;
	/**
	 * Timeout for waiting on data and on a pooled connection when requesting an OAuth token, so a stalled token
	 * endpoint cannot hold up the caller indefinitely.
	 */
	public static final int TOKEN_REQUEST_TIMEOUT = 10000;
	public static final String CHARACTER_ENCODING = "UTF-8";

	static {
		Logger.getLogger("org.apache.commons.httpclient.HttpMethodBase").setLevel(Level.OFF);
	}

	public static String fetchPage(String url) throws IOException {
		return fetchPage(url, Collections.emptyMap());
	}

	public static String fetchPage(String url, Map<String, String> headers) throws IOException {

		HttpClientBuilder clientBuilder = getHttpClientBuilder();

		try (CloseableHttpClient client = clientBuilder.build()) {

			HttpGet request = new HttpGet(url);
			request.addHeader("Accept-Encoding", "gzip");
			addHeaders(request, headers);

			try (CloseableHttpResponse response = client.execute(request)) {
				HttpEntity entity = response.getEntity();
				return EntityUtils.toString(entity, CHARACTER_ENCODING);
			}

		}

	}

	public static String loadFile(String url) throws IOException {

		HttpClientBuilder clientBuilder = getHttpClientBuilder();

		try (CloseableHttpClient client = clientBuilder.build()) {

			HttpGet request = new HttpGet(url);
			request.addHeader("Accept-Encoding", "gzip");

			try (CloseableHttpResponse response = client.execute(request)) {
				HttpEntity entity = response.getEntity();
				String filename = response.getFirstHeader("Content-Disposition").getValue().split("=")[1];

				try (FileOutputStream out = new FileOutputStream(filename)) {
					out.write(EntityUtils.toByteArray(entity));
					out.flush();
				}

				return "Stored in: " + filename;
			}

		}

	}

	public static String postMultipartXml(String url, String challengeResponse, String resultXml) throws IOException {
		return postMultipartXml(url, challengeResponse, resultXml, Collections.emptyMap());
	}

	public static String postMultipartXml(String url, String challengeResponse, String resultXml,
		Map<String, String> headers) throws IOException {

		HttpClientBuilder clientBuilder = getHttpClientBuilder();

		MultipartEntityBuilder entityBuilder = MultipartEntityBuilder.create();
		if (StringTool.isProvided(challengeResponse)) {
			entityBuilder.addTextBody("response", challengeResponse);
		}
		entityBuilder.addBinaryBody("f", resultXml.getBytes(CHARACTER_ENCODING), ContentType.TEXT_XML, "result.xml");

		return post(clientBuilder, url, entityBuilder.build(), headers);

	}

	public static String postAuthorizedForm(String url, String challengeResponse, String key, String payload) throws IOException {
		return postAuthorizedForm(url, challengeResponse, key, payload, Collections.emptyMap());
	}

	public static String postAuthorizedForm(String url, String challengeResponse, String key, String payload,
		Map<String, String> headers) throws IOException {

		HttpClientBuilder clientBuilder = getHttpClientBuilder();

		List<NameValuePair> params = new ArrayList<>();
		if (StringTool.isProvided(challengeResponse)) {
			params.add(new BasicNameValuePair("response", challengeResponse));
		}
		params.add(new BasicNameValuePair(key, payload));

		UrlEncodedFormEntity entity = new UrlEncodedFormEntity(params);
		return post(clientBuilder, url, entity, headers);
	}

	public static String postForm(String url, Map<String, String> formParameters, Map<String, String> headers)
		throws IOException {

		HttpClientBuilder clientBuilder = getHttpClientBuilder(RequestConfig.custom()
			.setSocketTimeout(TOKEN_REQUEST_TIMEOUT)
			.setConnectionRequestTimeout(TOKEN_REQUEST_TIMEOUT));

		List<NameValuePair> params = new ArrayList<>();
		formParameters.forEach((key, value) -> params.add(new BasicNameValuePair(key, value)));

		return post(clientBuilder, url, new UrlEncodedFormEntity(params, CHARACTER_ENCODING), headers);
	}

	public static String post(String url, File file) throws IOException {

		HttpClientBuilder clientBuilder = getHttpClientBuilder();

		return post(clientBuilder, url, new FileEntity(file), Collections.emptyMap());

	}

	private static String post(HttpClientBuilder clientBuilder, String url, HttpEntity entity,
		Map<String, String> headers) throws IOException {
		try (CloseableHttpClient client = clientBuilder.build()) {

			HttpPost request = new HttpPost(url);
			request.setEntity(entity);
			addHeaders(request, headers);

			try (CloseableHttpResponse response = client.execute(request)) {
				return EntityUtils.toString(response.getEntity(), CHARACTER_ENCODING);
			}

		}
	}

	private static void addHeaders(HttpRequestBase request, Map<String, String> headers) {
		if (headers != null) {
			headers.forEach(request::addHeader);
		}
	}

	private static HttpClientBuilder getHttpClientBuilder() {
		return getHttpClientBuilder(RequestConfig.custom());
	}

	private static HttpClientBuilder getHttpClientBuilder(RequestConfig.Builder requestBuilder) {
		requestBuilder.setConnectTimeout(CONNECTION_TIMEOUT);
		requestBuilder.setRedirectsEnabled(true);

		HttpClientBuilder clientBuilder = HttpClientBuilder.create();
		clientBuilder.setDefaultRequestConfig(requestBuilder.build());
		return clientBuilder;
	}
}
