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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.samples.petclinic.vet.Vet;
import org.springframework.samples.petclinic.vet.VetRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller for appointment booking module. Allows selecting pet, vet, date and time;
 * checks for overlaps (30 min slots); shows daily schedule and supports cancellation.
 */
@Controller
@RequestMapping("/appointments")
public class AppointmentController {

	private final AppointmentRepository appointments;

	private final OwnerRepository owners;

	private final VetRepository vets;

	public AppointmentController(AppointmentRepository appointments, OwnerRepository owners, VetRepository vets) {
		this.appointments = appointments;
		this.owners = owners;
		this.vets = vets;
	}

	@ModelAttribute("vets")
	public Collection<Vet> populateVets() {
		return this.vets.findAll();
	}

	@GetMapping
	public String showForm(ModelMap model) {
		model.put("appointment", new Appointment());
		model.put("pets", findAllPets());
		model.put("selectedDate", LocalDate.now());
		return "appointments/createOrUpdateAppointmentForm";
	}

	@GetMapping("/schedule")
	public String showSchedule(
			@RequestParam(value = "date",
					required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
			@RequestParam(value = "vetId", required = false) Integer vetId, ModelMap model) {

		if (date == null) {
			date = LocalDate.now();
		}
		model.put("selectedDate", date);
		model.put("selectedVetId", vetId);

		List<Appointment> dayAppointments = new ArrayList<>();
		if (vetId != null) {
			LocalDateTime dayStart = date.atStartOfDay();
			LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();
			dayAppointments = this.appointments.findByVetIdAndDate(vetId, dayStart, dayEnd);
		}
		else {

			LocalDateTime dayStart = date.atStartOfDay();
			LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();
			for (Vet v : this.vets.findAll()) {
				dayAppointments.addAll(this.appointments.findByVetIdAndDate(v.getId(), dayStart, dayEnd));
			}
			dayAppointments.sort((a, b) -> a.getStartTime().compareTo(b.getStartTime()));
		}

		model.put("dayAppointments", dayAppointments);
		model.put("pets", findAllPets());
		model.put("appointment", new Appointment());
		return "appointments/schedule";
	}

	@PostMapping("/new")
	public String processCreationForm(@ModelAttribute("appointment") Appointment appointment, BindingResult result,
			@RequestParam(value = "petId", required = false) Integer petId,
			@RequestParam(value = "vetId", required = false) Integer vetId,
			@RequestParam(value = "date",
					required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
			@RequestParam(value = "time", required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime time,
			ModelMap model, RedirectAttributes redirectAttributes) {

		if (petId == null) {
			result.reject("petRequired", "Выберите питомца");
		}
		if (vetId == null) {
			result.reject("vetRequired", "Выберите ветеринара");
		}
		if (date == null || time == null) {
			result.reject("dateTimeRequired", "Укажите дату и время");
		}

		Pet pet = findPetById(petId);
		Vet vet = findVetById(vetId);

		if (pet == null && petId != null) {
			result.reject("petNotFound", "Питомец не найден");
		}
		if (vet == null && vetId != null) {
			result.reject("vetNotFound", "Ветеринар не найден");
		}

		LocalDateTime start = null;
		if (date != null && time != null) {
			start = LocalDateTime.of(date, time);
		}

		if (start != null && vet != null) {

			LocalDateTime end = start.plusMinutes(30);
			LocalDateTime startMinus30 = start.minusMinutes(30);
			List<Appointment> candidates = this.appointments.findOverlapping(vet.getId(), startMinus30, end);

			boolean hasOverlap = false;
			for (Appointment a : candidates) {
				LocalDateTime aStart = a.getStartTime();
				LocalDateTime aEnd = aStart.plusMinutes(30);
				if (aStart.isBefore(end) && aEnd.isAfter(start)) {
					hasOverlap = true;
					break;
				}
			}
			if (hasOverlap) {
				result.reject("overlap", "Время пересекается с существующей записью этого врача");
			}
		}

		if (result.hasErrors() || pet == null || vet == null || start == null) {
			model.put("pets", findAllPets());
			model.put("selectedDate", date != null ? date : LocalDate.now());
			model.put("errorMessage",
					result.getAllErrors().isEmpty() ? null : result.getAllErrors().get(0).getDefaultMessage());
			return "appointments/createOrUpdateAppointmentForm";
		}

		appointment.setPet(pet);
		appointment.setVet(vet);
		appointment.setStartTime(start);
		this.appointments.save(appointment);

		redirectAttributes.addAttribute("date", date.toString());
		redirectAttributes.addAttribute("vetId", vetId);
		return "redirect:/appointments/schedule";
	}

	@PostMapping("/{appointmentId}/cancel")
	public String cancel(@PathVariable("appointmentId") int appointmentId,
			@RequestParam(value = "date",
					required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
			@RequestParam(value = "vetId", required = false) Integer vetId, RedirectAttributes redirectAttributes) {

		this.appointments.findById(appointmentId).ifPresent(this.appointments::delete);

		if (date == null) {
			date = LocalDate.now();
		}
		redirectAttributes.addAttribute("date", date.toString());
		if (vetId != null) {
			redirectAttributes.addAttribute("vetId", vetId);
		}
		return "redirect:/appointments/schedule";
	}

	private List<Pet> findAllPets() {
		List<Pet> pets = new ArrayList<>();
		this.owners.findAll().forEach(o -> pets.addAll(o.getPets()));
		return pets;
	}

	private Pet findPetById(Integer petId) {
		if (petId == null) {
			return null;
		}
		for (Owner o : this.owners.findAll()) {
			for (Pet p : o.getPets()) {
				if (p.getId() != null && p.getId().equals(petId)) {
					return p;
				}
			}
		}
		return null;
	}

	private Vet findVetById(Integer vetId) {
		if (vetId == null) {
			return null;
		}
		for (Vet v : this.vets.findAll()) {
			if (v.getId() != null && v.getId().equals(vetId)) {
				return v;
			}
		}
		return null;
	}

}
