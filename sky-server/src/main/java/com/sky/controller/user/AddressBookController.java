package com.sky.controller.user;

import com.sky.entity.AddressBook;
import com.sky.result.Result;
import com.sky.service.AddressBookService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/user/addressBook")
public class AddressBookController {
    private final AddressBookService service;

    public AddressBookController(AddressBookService service) {
        this.service = service;
    }

    @GetMapping("/list")
    public Result<List<AddressBook>> list() {
        return Result.success(service.list());
    }

    @GetMapping("/{id}")
    public Result<AddressBook> getById(@PathVariable("id") Long id) {
        return Result.success(service.getById(id));
    }

    @PostMapping
    public Result<Void> save(@RequestBody AddressBook address) {
        service.save(address);
        return Result.success();
    }

    @PutMapping
    public Result<Void> update(@RequestBody AddressBook address) {
        service.update(address);
        return Result.success();
    }

    @DeleteMapping
    public Result<Void> deleteById(@RequestParam("id") Long id) {
        service.deleteById(id);
        return Result.success();
    }

    @GetMapping("/default")
    public Result<AddressBook> getDefault() {
        return Result.success(service.getDefault());
    }

    @PutMapping("/default")
    public Result<Void> setDefault(@RequestBody AddressBook address) {
        service.setDefault(address.getId());
        return Result.success();
    }
}
