package com.radom07.medicalclinic.controller;

import com.radom07.medicalclinic.command.ChangePasswordCommand;
import com.radom07.medicalclinic.command.CreatePatientCommand;
import com.radom07.medicalclinic.command.UpdatePatientCommand;
import com.radom07.medicalclinic.exception.PatientAlreadyExistsException;
import com.radom07.medicalclinic.exception.PatientNotFoundException;
import com.radom07.medicalclinic.exception.UserNotFoundException;
import com.radom07.medicalclinic.model.dto.PageDto;
import com.radom07.medicalclinic.model.dto.PatientDto;
import com.radom07.medicalclinic.model.dto.UserDto;
import com.radom07.medicalclinic.service.PatientService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PatientController.class)
@AutoConfigureMockMvc
class PatientControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private PatientService patientService;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void getPatients_DataCorrect_Response200() throws Exception {
        // given
        List<PatientDto> patients = List.of(
                new PatientDto(1L, new UserDto(1L, "Jan", "Kowalski", "jan@test.pl", "jankowalski"),
                        "111222333", LocalDate.of(2015, 10, 25)),
                new PatientDto(2L, new UserDto(2L, "Anna", "Nowak", "anna@test.pl", "annanowak"),
                        "444555666", LocalDate.of(2018, 5, 12)),
                new PatientDto(3L, new UserDto(3L, "Piotr", "Wiśniewski", "piotr@test.pl", "piotrw"),
                        "555666777", LocalDate.of(2020, 1, 15))
        );
        PageDto<PatientDto> pageDto = new PageDto<>(patients, 0, 20, 2L, 1);
        when(patientService.getPatients(any(Pageable.class))).thenReturn(pageDto);
        // when & then
        mockMvc.perform(get("/patients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(3))
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].user.id").value(1))
                .andExpect(jsonPath("$.content[0].user.email").value("jan@test.pl"))
                .andExpect(jsonPath("$.content[0].user.firstName").value("Jan"))
                .andExpect(jsonPath("$.content[0].user.lastName").value("Kowalski"))
                .andExpect(jsonPath("$.content[0].user.userName").value("jankowalski"))
                .andExpect(jsonPath("$.content[0].phoneNumber").value("111222333"))
                .andExpect(jsonPath("$.content[0].birthday").value("2015-10-25"))
                .andExpect(jsonPath("$.content[1].user.lastName").value("Nowak"))
                .andExpect(jsonPath("$.content[2].user.email").value("piotr@test.pl"));
        verify(patientService).getPatients(any(Pageable.class));
        verifyNoMoreInteractions(patientService);
    }

    @Test
    void getPatientByEmail_DataCorrect_Response200() throws Exception {
        // given
        String email = "piotr@test.pl";
        PatientDto patientDto = new PatientDto(3L, new UserDto(3L, "Piotr", "Wiśniewski", "piotr@test.pl", "piotrw"),
                "555666777", LocalDate.of(2020, 1, 15));
        when(patientService.getByEmail(email)).thenReturn(patientDto);
        // when & then
        mockMvc.perform(get("/patients/{email}", email))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.user.id").value(3))
                .andExpect(jsonPath("$.user.email").value("piotr@test.pl"))
                .andExpect(jsonPath("$.user.firstName").value("Piotr"))
                .andExpect(jsonPath("$.user.lastName").value("Wiśniewski"))
                .andExpect(jsonPath("$.user.userName").value("piotrw"))
                .andExpect(jsonPath("$.phoneNumber").value("555666777"))
                .andExpect(jsonPath("$.birthday").value("2020-01-15"));
        verify(patientService).getByEmail(email);
        verifyNoMoreInteractions(patientService);
    }

    @Test
    void getPatientByEmail_PatientNotFound_Response404() throws Exception {
        // given
        String email = "piotr@test.pl";
        when(patientService.getByEmail(email)).thenThrow(new PatientNotFoundException("The patient with the provided email address does not exist"));
        // when & then
        mockMvc.perform(get("/patients/{email}", email))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("The patient with the provided email address does not exist"))
                .andExpect(jsonPath("$.path").value("/patients/piotr@test.pl"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void addPatient_DataCorrect_Response201() throws Exception {
        // given
        CreatePatientCommand command = new CreatePatientCommand(1L, "0001", "123456789", LocalDate.of(2015, 10, 25));
        PatientDto patientDto = new PatientDto(1L, new UserDto(1L, "Jan", "Kowalski", "test@test.pl", "jankowalski"),
                "123456789", LocalDate.of(2015, 10, 25));
        when(patientService.addPatient(command)).thenReturn(patientDto);
        // when & then
        mockMvc.perform(post("/patients")
                        .content(objectMapper.writeValueAsString(command))
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.user.id").value(1))
                .andExpect(jsonPath("$.user.email").value("test@test.pl"))
                .andExpect(jsonPath("$.user.firstName").value("Jan"))
                .andExpect(jsonPath("$.user.lastName").value("Kowalski"))
                .andExpect(jsonPath("$.user.userName").value("jankowalski"))
                .andExpect(jsonPath("$.phoneNumber").value("123456789"))
                .andExpect(jsonPath("$.birthday").value("2015-10-25"));
        verify(patientService).addPatient(command);
        verifyNoMoreInteractions(patientService);
    }

    @Test
    void addPatient_PatientAlreadyExists_Response409() throws Exception {
        // given
        CreatePatientCommand command = new CreatePatientCommand(1L, "0001", "123456789", LocalDate.of(2015, 10, 25));
        when(patientService.addPatient(command))
                .thenThrow(new PatientAlreadyExistsException("The patient with the provided IdCardNo already exists"));
        // when & then
        mockMvc.perform(post("/patients")
                        .content(objectMapper.writeValueAsString(command))
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("The patient with the provided IdCardNo already exists"))
                .andExpect(jsonPath("$.path").value("/patients"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void addPatient_UserNotFound_Response404() throws Exception {
        // given
        CreatePatientCommand command = new CreatePatientCommand(99L, "0001", "123456789", LocalDate.of(2015, 10, 25));
        when(patientService.addPatient(command))
                .thenThrow(new UserNotFoundException("The user with the provided id does not exist"));
        // when & then
        mockMvc.perform(post("/patients")
                        .content(objectMapper.writeValueAsString(command))
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("The user with the provided id does not exist"))
                .andExpect(jsonPath("$.path").value("/patients"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void addPatient_NullValues_Response400() throws Exception {
        // given
        String invalidPayload = """
                {
                    "userId": null,
                    "idCardNo": null,
                    "phoneNumber": null,
                    "birthday": null
                }
                """;
        // when & then
        mockMvc.perform(post("/patients")
                        .content(invalidPayload)
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.userId").exists())
                .andExpect(jsonPath("$.fieldErrors.idCardNo").exists())
                .andExpect(jsonPath("$.fieldErrors.phoneNumber").exists())
                .andExpect(jsonPath("$.fieldErrors.birthday").exists());
        verifyNoInteractions(patientService);
    }

    @Test
    void deletePatient_DataCorrect_Response204() throws Exception {
        // given
        String email = "test@test.pl";
        // when & then
        mockMvc.perform(delete("/patients/{email}", email))
                .andExpect(status().isNoContent());
        verify(patientService).deleteByEmail(email);
        verifyNoMoreInteractions(patientService);
    }

    @Test
    void deletePatient_PatientNotFound_Response404() throws Exception {
        // given
        String email = "test@test.pl";
        doThrow(new PatientNotFoundException("The patient with the provided email address does not exist"))
                .when(patientService).deleteByEmail(email);
        // when & then
        mockMvc.perform(delete("/patients/{email}", email))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("The patient with the provided email address does not exist"))
                .andExpect(jsonPath("$.path").value("/patients/test@test.pl"))
                .andExpect(jsonPath("$.timestamp").exists());
        verify(patientService).deleteByEmail(email);
    }

    @Test
    void updatePatient_DataCorrect_Response200() throws Exception {
        // given
        String email = "test@test.pl";
        UpdatePatientCommand command = new UpdatePatientCommand("test@test.pl", "Jan", "Kowalski",
                "123456789", "jankowalski", LocalDate.of(2015, 10, 25));
        PatientDto patientDto = new PatientDto(1L, new UserDto(1L, "Jan", "Kowalski", "test@test.pl", "jankowalski"),
                "123456789", LocalDate.of(2015, 10, 25));
        when(patientService.updatePatient(email, command)).thenReturn(patientDto);
        // when & then
        mockMvc.perform(put("/patients/{email}", email)
                        .content(objectMapper.writeValueAsString(command))
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.user.id").value(1))
                .andExpect(jsonPath("$.user.email").value("test@test.pl"))
                .andExpect(jsonPath("$.user.firstName").value("Jan"))
                .andExpect(jsonPath("$.user.lastName").value("Kowalski"))
                .andExpect(jsonPath("$.user.userName").value("jankowalski"))
                .andExpect(jsonPath("$.phoneNumber").value("123456789"))
                .andExpect(jsonPath("$.birthday").value("2015-10-25"));
        verify(patientService).updatePatient(email, command);
        verifyNoMoreInteractions(patientService);
    }

    @Test
    void updatePatient_PatientNotFound_Response404() throws Exception {
        // given
        String email = "test@test.pl";
        UpdatePatientCommand command = new UpdatePatientCommand("test@test.pl", "Jan", "Kowalski",
                "123456789", "jankowalski", LocalDate.of(2015, 10, 25));
        when(patientService.updatePatient(email, command))
                .thenThrow(new PatientNotFoundException("The patient with the provided email address does not exist"));
        // when & then
        mockMvc.perform(put("/patients/{email}", email)
                        .content(objectMapper.writeValueAsString(command))
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("The patient with the provided email address does not exist"))
                .andExpect(jsonPath("$.path").value("/patients/test@test.pl"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void updatePatient_NullValues_Response400() throws Exception {
        // given
        String email = "test@test.pl";
        String invalidPayload = """
                {
                    "email": null,
                    "firstName": null,
                    "lastName": null,
                    "phoneNumber": null,
                    "userName": null,
                    "birthday": null
                }
                """;
        // when & then
        mockMvc.perform(put("/patients/{email}", email)
                        .content(invalidPayload)
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.firstName").exists())
                .andExpect(jsonPath("$.fieldErrors.lastName").exists())
                .andExpect(jsonPath("$.fieldErrors.phoneNumber").exists())
                .andExpect(jsonPath("$.fieldErrors.userName").exists())
                .andExpect(jsonPath("$.fieldErrors.birthday").exists());
        verifyNoInteractions(patientService);
    }

    @Test
    void updatePassword_DataCorrect_Response200() throws Exception {
        // given
        String email = "test@test.pl";
        ChangePasswordCommand command = new ChangePasswordCommand("0000");
        PatientDto patientDto = new PatientDto(1L, new UserDto(1L, "Jan", "Kowalski", "test@test.pl", "jankowalski"),
                "123456789", LocalDate.of(2015, 10, 25));
        when(patientService.updatePassword(email, "0000")).thenReturn(patientDto);
        // when & then
        mockMvc.perform(patch("/patients/{email}/password", email)
                        .content(objectMapper.writeValueAsString(command))
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.user.id").value(1))
                .andExpect(jsonPath("$.user.email").value("test@test.pl"))
                .andExpect(jsonPath("$.user.firstName").value("Jan"))
                .andExpect(jsonPath("$.user.lastName").value("Kowalski"))
                .andExpect(jsonPath("$.user.userName").value("jankowalski"))
                .andExpect(jsonPath("$.phoneNumber").value("123456789"))
                .andExpect(jsonPath("$.birthday").value("2015-10-25"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.user.password").doesNotExist());
        verify(patientService).updatePassword(email, "0000");
        verifyNoMoreInteractions(patientService);
    }

    @Test
    void updatePassword_PatientNotFound_Response404() throws Exception {
        // given
        String email = "test@test.pl";
        ChangePasswordCommand command = new ChangePasswordCommand("0000");
        when(patientService.updatePassword(email, "0000"))
                .thenThrow(new PatientNotFoundException("The patient with the provided email address does not exist"));
        // when & then
        mockMvc.perform(patch("/patients/{email}/password", email)
                        .content(objectMapper.writeValueAsString(command))
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("The patient with the provided email address does not exist"))
                .andExpect(jsonPath("$.path").value("/patients/test@test.pl/password"))
                .andExpect(jsonPath("$.timestamp").exists());
    }
}