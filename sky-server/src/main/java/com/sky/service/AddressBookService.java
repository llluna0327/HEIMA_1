package com.sky.service;

import com.sky.entity.AddressBook;
import java.util.List;

public interface AddressBookService {
    List<AddressBook> list();
    AddressBook getById(Long id);
    void save(AddressBook address);
    void update(AddressBook address);
    void deleteById(Long id);
    AddressBook getDefault();
    void setDefault(Long id);
}
