package com.smartcampus.resource;

import com.smartcampus.model.SensorReading;
import com.smartcampus.store.CampusStore;

import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.List;

@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SensorReadingResource {

    private final String sensorId;

    public SensorReadingResource(String sensorId) {
        this.sensorId = sensorId;
    }

    @GET
    public Response getReadingHistory() {
        List<SensorReading> readings = CampusStore.getReadingsForSensor(sensorId);
        return Response.ok(readings).build();
    }

    @POST
    public Response addReading(SensorReading sensorReading) {
        SensorReading createdReading = CampusStore.addReading(sensorId, sensorReading);
        return Response.status(Response.Status.CREATED).entity(createdReading).build();
    }
}
