package xyz.wmmp.bandform_backend.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import xyz.wmmp.bandform_backend.data.Instrument;
import xyz.wmmp.bandform_backend.repositories.InstrumentRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.HashMap;
import java.util.Set;
import java.util.stream.Collectors;


@Service
public class InstrumentService {
        private static final Logger log = LoggerFactory.getLogger(InstrumentService.class);
        private final InstrumentRepository instrumentRepository;

        @Autowired
        public InstrumentService(InstrumentRepository instrumentRepository){
            this.instrumentRepository = instrumentRepository;
        }

        /**
         * Like getInstrumentsByNameAndAddIfNecessary but never writes: a name
         * nobody has used yet comes back as an unsaved Instrument that matches
         * no musician. For previews and counts, which shouldn't create rows.
         */
        public List<Instrument> lookupWithoutCreating(List<String> instrumentNames){
                Map<String, Instrument> byName = new HashMap<>();
                for (Instrument i : instrumentRepository.findByNameIn(instrumentNames)) {
                        byName.putIfAbsent(i.getName(), i);
                }
                return new ArrayList<>(instrumentNames.stream()
                        .map(n -> byName.computeIfAbsent(n, name -> new Instrument(null, name)))
                        .toList());
        }

        /**
         * Looks up instruments by name, creating any that don't exist yet. The
         * result lines up with {@code instrumentNames}: same order, and a name
         * listed twice (e.g. a band needing two guitarists) appears twice.
         */
        public List<Instrument> getInstrumentsByNameAndAddIfNecessary(List<String> instrumentNames){

                Map<String, Instrument> byName = new HashMap<>();
                for (Instrument i : instrumentRepository.findByNameIn(instrumentNames)) {
                        byName.putIfAbsent(i.getName(), i);
                }

                List<Instrument> newInstruments = new LinkedHashSet<>(instrumentNames).stream()
                        .filter(n -> !byName.containsKey(n))
                        .map(n -> {
                                Instrument i = new Instrument();
                                i.setName(n);
                                return i;
                        })
                        .collect(Collectors.toList());

                if(!newInstruments.isEmpty()){
                        log.info(newInstruments.size() + " new instruments were added to the database.");
                        instrumentRepository.saveAll(newInstruments).forEach(i -> byName.put(i.getName(), i));
                }

                return new ArrayList<>(instrumentNames.stream().map(byName::get).toList());
        }
}
