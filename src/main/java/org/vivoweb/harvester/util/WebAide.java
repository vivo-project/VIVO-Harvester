/*******************************************************************************
 * Copyright (c) 2010-2011 VIVO Harvester Team. For full list of contributors, please see the AUTHORS file provided.
 * All rights reserved.
 * This program and the accompanying materials are made available under the terms of the new BSD license which accompanies this distribution, and is available at http://www.opensource.org/licenses/bsd-license.html
 ******************************************************************************/
package org.vivoweb.harvester.util;

import static java.net.HttpURLConnection.HTTP_OK;
import static java.net.http.HttpResponse.BodyHandlers.ofInputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpClient.Version;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
/**
 * @author Christopher Haines (hainesc@ctrip.ufl.edu)
 */
public class WebAide {

	/**
	 * Limit of retries for each request
	 */
	private static final int RETRY_LIMIT = 5;

	/**
	 * Seconds for the connection to wait before it is terminated 
	 */
	private static final int CONNECTION_TIMEOUT = 5;

	/**
	 * Milliseconds to wait before next try in case the previous try failed  
	 */
	private static final int SLEEP_TIME = 1000;

	private static Logger log = LoggerFactory.getLogger(WebAide.class);

	/**
	 * Get the contents of a url
	 * @param url the url to grab
	 * @return the contents
	 * @throws IOException error reading
	 */
	public static String getURLContents(String url) throws IOException {
		StringBuilder sb = new StringBuilder();
        BufferedReader br = new BufferedReader(new InputStreamReader(tryStreamRequest(url, 1)));
        String s;
        while((s = br.readLine()) != null) {
            sb.append(s);
        }
		return sb.toString();
	}
	
	/**
	 * @param url the url to grab
	 * @return the contents
	 */
	public static InputStream getInputStream(String url) {
		return tryStreamRequest(url, 1);
	}

	private static InputStream tryStreamRequest(String url, int retryCount) {
		if(retryCount > RETRY_LIMIT) {
			throw new RuntimeException(String.format("Exceeded retries number for %s", url));
		}
		HttpResponse<InputStream> response;
		try {
			response = doStreamRequest(url);
			if(response.statusCode() != HTTP_OK) {
				Thread.sleep(SLEEP_TIME);
				return tryStreamRequest(url, retryCount + 1);
			}
			return response.body();
		} catch(Exception e) {
			log.error(e.getLocalizedMessage(), e);
			return tryStreamRequest(url, retryCount + 1);
		}
	}
	
	private static HttpResponse<InputStream> doStreamRequest(String url) {
		try {
			HttpClient client = HttpClient
				.newBuilder()
				.version(Version.HTTP_2)
				.followRedirects(Redirect.NORMAL)
				.connectTimeout(Duration.ofSeconds(CONNECTION_TIMEOUT))
				.build();
			HttpRequest request = HttpRequest
				.newBuilder(new URI(url))
				.version(HttpClient.Version.HTTP_2)
				.GET()
				.build();
			HttpResponse<InputStream> response = client.send(request, ofInputStream());
			return response;
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}
	
}
