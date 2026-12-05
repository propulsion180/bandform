package xyz.wmmp.bandform_backend.services;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import xyz.wmmp.bandform_backend.data.Instrument;
import xyz.wmmp.bandform_backend.repositories.InstrumentRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InstrumentServiceTest {

    @Mock private InstrumentRepository instrumentRepository;
    @InjectMocks private InstrumentService instrumentService;

    @Test
    @SuppressWarnings("unchecked")
    void keepsOrderAndDuplicatesAndCreatesEachNewNameOnce() {
        Instrument guitar = new Instrument(1L, "Guitar");
        when(instrumentRepository.findByNameIn(anyList())).thenReturn(List.of(guitar));
        when(instrumentRepository.saveAll(anyList())).thenAnswer(inv -> {
            List<Instrument> saved = inv.getArgument(0);
            saved.forEach(i -> i.setId(9L));
            return saved;
        });

        List<Instrument> result = instrumentService.getInstrumentsByNameAndAddIfNecessary(
                List.of("Guitar", "Theremin", "Guitar", "Theremin"));

        assertThat(result).extracting(Instrument::getName).containsExactly("Guitar", "Theremin", "Guitar", "Theremin");
        ArgumentCaptor<List<Instrument>> created = ArgumentCaptor.forClass(List.class);
        verify(instrumentRepository).saveAll(created.capture());
        assertThat(created.getValue()).extracting(Instrument::getName).containsExactly("Theremin");
    }
}
