package com.smartcampus.store;

import com.smartcampus.exception.LinkedResourceNotFoundException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.exception.RoomNotEmptyException;
import com.smartcampus.exception.SensorUnavailableException;
import com.smartcampus.model.Room;
import com.smartcampus.model.Sensor;
import com.smartcampus.model.SensorReading;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public final class CampusStore {

    private static final Object LOCK = new Object();
    private static final Map<String, Room> ROOMS = Collections.synchronizedMap(new LinkedHashMap<String, Room>());
    private static final Map<String, Sensor> SENSORS = Collections.synchronizedMap(new LinkedHashMap<String, Sensor>());
    private static final Map<String, List<SensorReading>> READINGS = Collections.synchronizedMap(new LinkedHashMap<String, List<SensorReading>>());

    static {
        Room library = new Room("LIB-301", "Library Quiet Study", 120, new ArrayList<String>());
        Room lab = new Room("ENG-210", "Engineering Lab", 40, new ArrayList<String>());
        Room hall = new Room("SCI-110", "Science Lecture Hall", 180, new ArrayList<String>());

        ROOMS.put(library.getId(), library);
        ROOMS.put(lab.getId(), lab);
        ROOMS.put(hall.getId(), hall);

        Sensor co2Sensor = new Sensor("CO2-001", "CO2", "ACTIVE", 420.5, "LIB-301");
        Sensor occupancySensor = new Sensor("OCC-001", "Occupancy", "ACTIVE", 18.0, "ENG-210");
        Sensor maintenanceSensor = new Sensor("TEMP-001", "Temperature", "MAINTENANCE", 23.4, "SCI-110");

        SENSORS.put(co2Sensor.getId(), co2Sensor);
        SENSORS.put(occupancySensor.getId(), occupancySensor);
        SENSORS.put(maintenanceSensor.getId(), maintenanceSensor);

        ROOMS.get("LIB-301").getSensorIds().add("CO2-001");
        ROOMS.get("ENG-210").getSensorIds().add("OCC-001");
        ROOMS.get("SCI-110").getSensorIds().add("TEMP-001");

        List<SensorReading> co2Readings = new ArrayList<SensorReading>();
        co2Readings.add(new SensorReading(UUID.randomUUID().toString(), System.currentTimeMillis() - 600000, 415.2));
        co2Readings.add(new SensorReading(UUID.randomUUID().toString(), System.currentTimeMillis() - 300000, 420.5));
        READINGS.put("CO2-001", co2Readings);

        List<SensorReading> occupancyReadings = new ArrayList<SensorReading>();
        occupancyReadings.add(new SensorReading(UUID.randomUUID().toString(), System.currentTimeMillis() - 180000, 18.0));
        READINGS.put("OCC-001", occupancyReadings);

        READINGS.put("TEMP-001", new ArrayList<SensorReading>());
    }

    private CampusStore() {
    }

    public static List<Room> getAllRooms() {
        synchronized (LOCK) {
            List<Room> result = new ArrayList<Room>();
            for (Room room : ROOMS.values()) {
                result.add(copyRoom(room));
            }
            return result;
        }
    }

    public static Room getRoom(String roomId) {
        synchronized (LOCK) {
            Room room = ROOMS.get(roomId);
            if (room == null) {
                throw new ResourceNotFoundException("Room with ID " + roomId + " was not found.");
            }
            return copyRoom(room);
        }
    }

    public static Room createRoom(Room room) {
        synchronized (LOCK) {
            Room stored = new Room(room.getId(), room.getName(), room.getCapacity(), new ArrayList<String>());
            ROOMS.put(stored.getId(), stored);
            return copyRoom(stored);
        }
    }

    public static void deleteRoom(String roomId) {
        synchronized (LOCK) {
            Room room = ROOMS.get(roomId);
            if (room == null) {
                throw new ResourceNotFoundException("Room with ID " + roomId + " was not found.");
            }
            if (!room.getSensorIds().isEmpty()) {
                throw new RoomNotEmptyException("Room " + roomId + " cannot be deleted because sensors are still assigned to it.");
            }
            ROOMS.remove(roomId);
        }
    }

    public static List<Sensor> getSensors(String type) {
        synchronized (LOCK) {
            List<Sensor> result = new ArrayList<Sensor>();
            for (Sensor sensor : SENSORS.values()) {
                if (type == null || type.trim().isEmpty() || sensor.getType().equalsIgnoreCase(type.trim())) {
                    result.add(copySensor(sensor));
                }
            }
            return result;
        }
    }

    public static Sensor getSensor(String sensorId) {
        synchronized (LOCK) {
            Sensor sensor = SENSORS.get(sensorId);
            if (sensor == null) {
                throw new ResourceNotFoundException("Sensor with ID " + sensorId + " was not found.");
            }
            return copySensor(sensor);
        }
    }

    public static Sensor createSensor(Sensor sensor) {
        synchronized (LOCK) {
            Room room = ROOMS.get(sensor.getRoomId());
            if (room == null) {
                throw new LinkedResourceNotFoundException("Cannot create sensor because room " + sensor.getRoomId() + " does not exist.");
            }

            Sensor stored = new Sensor(sensor.getId(), sensor.getType(), sensor.getStatus(), sensor.getCurrentValue(), sensor.getRoomId());
            SENSORS.put(stored.getId(), stored);
            room.getSensorIds().add(stored.getId());
            READINGS.put(stored.getId(), new ArrayList<SensorReading>());
            return copySensor(stored);
        }
    }

    public static List<SensorReading> getReadingsForSensor(String sensorId) {
        synchronized (LOCK) {
            if (!SENSORS.containsKey(sensorId)) {
                throw new ResourceNotFoundException("Sensor with ID " + sensorId + " was not found.");
            }
            List<SensorReading> sensorReadings = READINGS.get(sensorId);
            if (sensorReadings == null) {
                return new ArrayList<SensorReading>();
            }
            return sensorReadings.stream().map(CampusStore::copyReading).collect(Collectors.toList());
        }
    }

    public static SensorReading addReading(String sensorId, SensorReading reading) {
        synchronized (LOCK) {
            Sensor sensor = SENSORS.get(sensorId);
            if (sensor == null) {
                throw new ResourceNotFoundException("Sensor with ID " + sensorId + " was not found.");
            }
            if ("MAINTENANCE".equalsIgnoreCase(sensor.getStatus())) {
                throw new SensorUnavailableException("Sensor " + sensorId + " is in MAINTENANCE mode and cannot accept new readings.");
            }

            SensorReading stored = new SensorReading();
            stored.setId(reading.getId() == null || reading.getId().trim().isEmpty() ? UUID.randomUUID().toString() : reading.getId());
            stored.setTimestamp(reading.getTimestamp() <= 0 ? System.currentTimeMillis() : reading.getTimestamp());
            stored.setValue(reading.getValue());

            List<SensorReading> sensorReadings = READINGS.get(sensorId);
            if (sensorReadings == null) {
                sensorReadings = new ArrayList<SensorReading>();
                READINGS.put(sensorId, sensorReadings);
            }

            // keep the reading history tied to the current sensor
            sensorReadings.add(stored);
            // update the current reading snapshot on the parent sensor
            sensor.setCurrentValue(stored.getValue());

            return copyReading(stored);
        }
    }

    private static Room copyRoom(Room room) {
        return new Room(room.getId(), room.getName(), room.getCapacity(), new ArrayList<String>(room.getSensorIds()));
    }

    private static Sensor copySensor(Sensor sensor) {
        return new Sensor(sensor.getId(), sensor.getType(), sensor.getStatus(), sensor.getCurrentValue(), sensor.getRoomId());
    }

    private static SensorReading copyReading(SensorReading reading) {
        return new SensorReading(reading.getId(), reading.getTimestamp(), reading.getValue());
    }
}
