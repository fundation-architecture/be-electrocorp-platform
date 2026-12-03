package com.electrocorp.electrocorpplatform.devicecontrol.application.internal.facades;

import com.electrocorp.electrocorpplatform.devicecontrol.domain.repositories.DeviceGroupRepository;
import com.electrocorp.electrocorpplatform.devicecontrol.domain.repositories.DeviceRepository;
import com.electrocorp.electrocorpplatform.devicecontrol.domain.repositories.RoutineRepository;
import com.electrocorp.electrocorpplatform.reporting.domain.repositories.EnergyGoalRepository;
import com.electrocorp.electrocorpplatform.shared.contracts.core.CoreOwnershipFacade;
import com.electrocorp.electrocorpplatform.workplace.domain.model.aggregates.Room;
import com.electrocorp.electrocorpplatform.workplace.domain.repositories.LocationRepository;
import com.electrocorp.electrocorpplatform.workplace.domain.repositories.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementacion local del contrato de propiedad de recursos de core-service (Device Control, Workplace
 * y Reporting). Notifications la usa para validar el origen de una alerta.
 */
@Service
@RequiredArgsConstructor
public class CoreOwnershipFacadeImpl implements CoreOwnershipFacade {

    private final DeviceRepository deviceRepository;
    private final DeviceGroupRepository deviceGroupRepository;
    private final RoutineRepository routineRepository;
    private final LocationRepository locationRepository;
    private final RoomRepository roomRepository;
    private final EnergyGoalRepository energyGoalRepository;

    @Override
    @Transactional(readOnly = true)
    public void ensureSourceBelongsToUser(Long userId, String sourceType, Long id) {
        switch (sourceType == null ? "" : sourceType.trim().toUpperCase()) {
            case "DEVICE" -> deviceRepository.findByIdAndUserId(id, userId)
                    .orElseThrow(() -> new IllegalArgumentException("Alert source device was not found."));
            case "GROUP" -> deviceGroupRepository.findById(id)
                    .filter(group -> group.getUserId().equals(userId))
                    .orElseThrow(() -> new IllegalArgumentException("Alert source group was not found."));
            case "ROUTINE" -> routineRepository.findByIdAndUserId(id, userId)
                    .orElseThrow(() -> new IllegalArgumentException("Alert source routine was not found."));
            case "WORKPLACE" -> locationRepository.findById(id)
                    .filter(location -> location.getUserId().equals(userId))
                    .orElseThrow(() -> new IllegalArgumentException("Alert source workplace was not found."));
            case "ROOM" -> {
                Room room = roomRepository.findById(id)
                        .orElseThrow(() -> new IllegalArgumentException("Alert source room was not found."));
                locationRepository.findById(room.getLocationId())
                        .filter(location -> location.getUserId().equals(userId))
                        .orElseThrow(() -> new IllegalArgumentException("Alert source room does not belong to user."));
            }
            case "GOAL" -> energyGoalRepository.findById(id)
                    .filter(goal -> goal.getUserId().equals(userId))
                    .orElseThrow(() -> new IllegalArgumentException("Alert source goal was not found."));
            default -> {
            }
        }
    }
}
