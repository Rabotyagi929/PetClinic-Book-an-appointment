# CHANGES — Внесённые изменения

## Добавленные файлы

- `src/main/java/.../owner/Appointment.java` — сущность записи на приём
- `src/main/java/.../owner/AppointmentRepository.java` — репозиторий (выборка на день, поиск пересечений)
- `src/main/java/.../owner/AppointmentController.java` — форма, расписание, создание, отмена
- `src/main/resources/templates/appointments/createOrUpdateAppointmentForm.html` — форма записи
- `src/main/resources/templates/appointments/schedule.html` — расписание на день

## Изменённые файлы

- `src/main/resources/db/h2/schema.sql` — таблица `appointments` (pet_id, vet_id, start_time, FK, индексы)
- `src/main/resources/templates/fragments/layout.html` — пункт меню «Запись на приём»

## Ключевая логика

- Длительность приёма фиксирована: 30 минут (`getEndTime()`).
- Пересечение: интервал `[start; start+30)` не должен пересекаться с существующими записями выбранного врача.
- После успешного сохранения — редирект на расписание с `date` в формате `yyyy-MM-dd`.
- Отмена записи удаляет строку из `appointments` и освобождает слот.

## Репозиторий

https://github.com/Rabotyagi929/PetClinic-Book-an-appointment
