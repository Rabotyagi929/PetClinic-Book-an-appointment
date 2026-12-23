/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.owner;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repository for Appointment entities.
 */
public interface AppointmentRepository extends JpaRepository<Appointment, Integer> {

	@Query("SELECT a FROM Appointment a WHERE a.vet.id = :vetId AND a.startTime >= :dayStart AND a.startTime < :dayEnd ORDER BY a.startTime")
	List<Appointment> findByVetIdAndDate(@Param("vetId") Integer vetId, @Param("dayStart") LocalDateTime dayStart,
			@Param("dayEnd") LocalDateTime dayEnd);

	@Query("SELECT a FROM Appointment a WHERE a.vet.id = :vetId AND a.startTime < :end AND a.startTime >= :startMinus30 ORDER BY a.startTime")
	List<Appointment> findOverlapping(@Param("vetId") Integer vetId, @Param("startMinus30") LocalDateTime startMinus30,
			@Param("end") LocalDateTime end);

	List<Appointment> findByPetIdOrderByStartTimeAsc(Integer petId);

}
