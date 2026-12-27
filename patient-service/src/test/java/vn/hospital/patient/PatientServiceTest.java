package vn.hospital.patient;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import vn.hospital.common.error.BusinessException;

class PatientServiceTest {
    private final PatientRepository repository = mock(PatientRepository.class);
    private final PatientService service = new PatientService(repository);

    @Test
    void rejectsDuplicatePhone() {
        when(repository.existsByPhone("0900000009")).thenReturn(true);
        PatientRequest request = new PatientRequest("Demo", LocalDate.of(1990, 1, 1), Patient.Gender.OTHER, "0900000009", null);

        assertThatThrownBy(() -> service.create(request)).isInstanceOf(BusinessException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void missingPatientIsNotFound() {
        when(repository.findByIdAndActiveTrue(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(5L)).isInstanceOf(BusinessException.class).hasMessageContaining("id=5");
    }
}
