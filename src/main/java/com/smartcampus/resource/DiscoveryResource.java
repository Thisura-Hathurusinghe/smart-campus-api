package com.smartcampus.resource;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;
import java.util.LinkedHashMap;
import java.util.Map;

@Path("")
@Produces(MediaType.APPLICATION_JSON)
public class DiscoveryResource {

    @GET
    public Response discover(@Context UriInfo uriInfo) {
        String baseUri = uriInfo.getAbsolutePath().toString();

        Map<String, Object> metadata = new LinkedHashMap<String, Object>();
        metadata.put("apiName", "Smart Campus Sensor & Room Management API");
        metadata.put("version", "v1");
        metadata.put("adminContact", "hamed.hamzeh@westminster.ac.uk");

        Map<String, String> resources = new LinkedHashMap<String, String>();
        resources.put("rooms", baseUri + "/rooms");
        resources.put("sensors", baseUri + "/sensors");

        Map<String, Object> response = new LinkedHashMap<String, Object>();
        response.put("metadata", metadata);
        response.put("resources", resources);
        response.put("message", "API discovery endpoint is online.");

        return Response.ok(response).build();
    }
}
