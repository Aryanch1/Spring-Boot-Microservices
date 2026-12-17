package com.aryanmouli.gateway;
import java.util.Map;
/**
 * Port for the gateway's outbound call. The production adapter speaks HTTP;
 * tests substitute an in-process fake, so routing and header propagation are
 * verified without a live network.
 */
public interface UpstreamClient {
    record UpstreamResponse(int status, String contentType, byte[] body) {}
    UpstreamResponse send(String method, String url, Map<String, String> headers, byte[] body) throws Exception;
}
