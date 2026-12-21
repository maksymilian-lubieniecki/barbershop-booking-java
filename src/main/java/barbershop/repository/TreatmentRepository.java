package barbershop.repository;

import barbershop.model.Treatment;

import java.util.List;
import java.util.Optional;

public interface TreatmentRepository {
    Treatment save(Treatment treatment);
    Optional<Treatment> findById(int id);
    List<Treatment> findAll();
}
