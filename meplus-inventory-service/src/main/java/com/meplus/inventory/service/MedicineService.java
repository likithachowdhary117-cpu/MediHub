package com.meplus.inventory.service;

import com.meplus.inventory.dto.MedicineDto;
import com.meplus.inventory.model.Medicine;
import com.meplus.inventory.model.Supplier;
import com.meplus.inventory.repository.MedicineRepository;
import com.meplus.inventory.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MedicineService {
    private final MedicineRepository medicineRepository;
    private final SupplierRepository supplierRepository;

    public MedicineDto addMedicine(MedicineDto dto) {
        Supplier supplier = null;
        if (dto.getSupplierId() != null)
            supplier = supplierRepository.findById(dto.getSupplierId()).orElse(null);
        Medicine medicine = Medicine.builder()
                .name(dto.getName()).genericName(dto.getGenericName())
                .manufacturer(dto.getManufacturer()).category(dto.getCategory())
                .description(dto.getDescription()).price(dto.getPrice())
                .lowStockThreshold(dto.getLowStockThreshold())
                .prescriptionRequired(dto.isPrescriptionRequired())
                .active(true).supplier(supplier).build();
        medicine = medicineRepository.save(medicine);
        return toDto(medicine);
    }

    public List<MedicineDto> getAllMedicines() {
        return medicineRepository.findByActiveTrue().stream().map(this::toDto).collect(Collectors.toList());
    }

    public MedicineDto getMedicineById(Long id) {
        return toDto(medicineRepository.findById(id).orElseThrow(() -> new RuntimeException("Medicine not found")));
    }

    public List<MedicineDto> searchMedicines(String keyword) {
        return medicineRepository.searchByName(keyword).stream().map(this::toDto).collect(Collectors.toList());
    }

    public MedicineDto updateMedicine(Long id, MedicineDto dto) {
        Medicine medicine = medicineRepository.findById(id).orElseThrow(() -> new RuntimeException("Medicine not found"));
        medicine.setName(dto.getName()); medicine.setGenericName(dto.getGenericName());
        medicine.setManufacturer(dto.getManufacturer()); medicine.setCategory(dto.getCategory());
        medicine.setPrice(dto.getPrice()); medicine.setDescription(dto.getDescription());
        medicine.setPrescriptionRequired(dto.isPrescriptionRequired());
        medicine.setLowStockThreshold(dto.getLowStockThreshold());
        return toDto(medicineRepository.save(medicine));
    }

    public void deleteMedicine(Long id) {
        Medicine medicine = medicineRepository.findById(id).orElseThrow();
        medicine.setActive(false);
        medicineRepository.save(medicine);
    }

    private MedicineDto toDto(Medicine m) {
        return MedicineDto.builder()
                .id(m.getId()).name(m.getName()).genericName(m.getGenericName())
                .manufacturer(m.getManufacturer()).category(m.getCategory())
                .description(m.getDescription()).price(m.getPrice())
                .lowStockThreshold(m.getLowStockThreshold())
                .prescriptionRequired(m.isPrescriptionRequired()).active(m.isActive())
                .supplierId(m.getSupplier() != null ? m.getSupplier().getId() : null)
                .supplierName(m.getSupplier() != null ? m.getSupplier().getName() : null)
                .build();
    }
}
