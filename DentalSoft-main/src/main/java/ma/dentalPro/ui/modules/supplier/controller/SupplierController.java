package ma.dentalPro.ui.modules.supplier.controller;

import ma.dentalPro.ui.modules.supplier.model.Supplier;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class SupplierController {
    private final List<Supplier> suppliers = new ArrayList<>();
    private int nextId = 1;

    public SupplierController() {
        addSupplier(new Supplier(0, "DentalMed Maroc", "+212 5 37 00 11 22", "contact@dentalmed.ma", "Rabat", "Matériel dentaire"));
        addSupplier(new Supplier(0, "PharmaPro Santé", "+212 5 22 33 44 55", "ventes@pharmapro.ma", "Casablanca", "Consommables & Anesthésie"));
    }

    public List<Supplier> getAllSuppliers() {
        return new ArrayList<>(suppliers);
    }

    public void addSupplier(Supplier supplier) {
        if (supplier == null) return;
        supplier.setId(nextId++);
        suppliers.add(supplier);
    }

    public boolean updateSupplier(Supplier updated) {
        if (updated == null) return false;
        for (int i = 0; i < suppliers.size(); i++) {
            if (suppliers.get(i).getId() == updated.getId()) {
                suppliers.set(i, updated);
                return true;
            }
        }
        return false;
    }

    public boolean deleteSupplier(int id) {
        return suppliers.removeIf(s -> s.getId() == id);
    }

    public List<Supplier> searchSuppliers(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllSuppliers();
        }
        String query = keyword.trim().toLowerCase();
        return suppliers.stream()
                .filter(s -> (s.getName() != null && s.getName().toLowerCase().contains(query))
                        || (s.getPhone() != null && s.getPhone().toLowerCase().contains(query))
                        || (s.getEmail() != null && s.getEmail().toLowerCase().contains(query))
                        || (s.getSpecialty() != null && s.getSpecialty().toLowerCase().contains(query)))
                .collect(Collectors.toList());
    }
}