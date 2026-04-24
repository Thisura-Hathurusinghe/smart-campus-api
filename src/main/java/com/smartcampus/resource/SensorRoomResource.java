package com.smartcampus.resource;

import com.smartcampus.model.Room;
import com.smartcampus.store.CampusStore;

import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Path("/rooms")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SensorRoomResource {

    @GET
    public Response getAllRooms() {
        List<Room> rooms = CampusStore.getAllRooms();
        return Response.ok(rooms).build();
    }

    @POST
    public Response createRoom(Room room, @Context UriInfo uriInfo) {
        Room createdRoom = CampusStore.createRoom(room);
        URI location = uriInfo.getAbsolutePathBuilder().path(createdRoom.getId()).build();
        return Response.created(location).entity(createdRoom).build();
    }

    @GET
    @Path("/{roomId}")
    public Response getRoomById(@PathParam("roomId") String roomId) {
        Room room = CampusStore.getRoom(roomId);
        return Response.ok(room).build();
    }

    @DELETE
    @Path("/{roomId}")
    public Response deleteRoom(@PathParam("roomId") String roomId) {
        CampusStore.deleteRoom(roomId);

        Map<String, String> response = new LinkedHashMap<String, String>();
        response.put("message", "Room " + roomId + " was deleted successfully.");
        // simple success response for the video demo
        return Response.ok(response).build();
    }
}
