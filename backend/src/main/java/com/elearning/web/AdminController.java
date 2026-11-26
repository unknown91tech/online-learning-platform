package com.elearning.web;

import com.elearning.algorithms.BenchmarkService;
import com.elearning.algorithms.BenchmarkService.BenchmarkReport;
import com.elearning.common.PageResult;
import com.elearning.exception.ValidationException;
import com.elearning.importer.ImportService;
import com.elearning.importer.ImportService.ImportReport;
import com.elearning.importer.SampleDataGenerator;
import com.elearning.query.AdminQueries.UserRow;
import com.elearning.service.AdminService;
import com.elearning.web.dto.AdminDtos.CreateUserRequest;
import com.elearning.web.dto.AdminDtos.SetPasswordRequest;
import com.elearning.web.dto.AuthDtos.UserDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

/** Admin endpoints (role ADMIN required): statistics, users, Excel import, benchmark. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final AdminService adminService;
    private final ImportService importService;
    private final BenchmarkService benchmarkService;

    public AdminController(AdminService adminService, ImportService importService,
                           BenchmarkService benchmarkService) {
        this.adminService = adminService;
        this.importService = importService;
        this.benchmarkService = benchmarkService;
    }

    @GetMapping("/stats")
    public Map<String, Long> stats() {
        return adminService.stats();
    }

    /** GET /api/admin/users?search=anna&role=STUDENT&sort=name&page=0&size=20 */
    @GetMapping("/users")
    public PageResult<UserRow> users(@RequestParam(required = false) String search,
                                     @RequestParam(required = false) String role,
                                     @RequestParam(defaultValue = "name") String sort,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size) {
        return adminService.searchUsers(search, role, sort, page, size);
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto createUser(@Valid @RequestBody CreateUserRequest request) {
        return adminService.createUser(request);
    }

    @PutMapping("/users/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setPassword(@PathVariable long id, @Valid @RequestBody SetPasswordRequest request) {
        adminService.setPassword(id, request.password());
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable long id) {
        adminService.deleteUser(id);
    }

    /** Downloads a generated sample workbook, e.g. ?students=10000&invalid=true */
    @GetMapping("/import/sample")
    public ResponseEntity<byte[]> sample(@RequestParam(defaultValue = "10000") int students,
                                         @RequestParam(defaultValue = "false") boolean invalid) throws IOException {
        if (students < 1 || students > 50_000) {
            throw new ValidationException("students must be between 1 and 50000");
        }
        byte[] file = new SampleDataGenerator().generate(students, invalid);
        String name = "elearning-sample-" + students + (invalid ? "-with-errors" : "") + ".xlsx";
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + name + "\"")
                .body(file);
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportReport importExcel(@RequestPart("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new ValidationException("Please choose an .xlsx file");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (!name.endsWith(".xlsx")) {
            throw new ValidationException("Only .xlsx files are supported");
        }
        try (InputStream in = file.getInputStream()) {
            return importService.importWorkbook(in);
        }
    }

    @GetMapping("/benchmark")
    public BenchmarkReport benchmark(@RequestParam(defaultValue = "1000") int lookups) {
        return benchmarkService.run(lookups);
    }
}
