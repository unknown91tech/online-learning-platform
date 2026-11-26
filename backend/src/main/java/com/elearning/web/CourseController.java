package com.elearning.web;

import com.elearning.common.PageResult;
import com.elearning.query.CatalogQueries.CourseSummary;
import com.elearning.service.CertificateService;
import com.elearning.service.CourseService;
import com.elearning.web.dto.CourseDtos.CertificateDto;
import com.elearning.web.dto.CourseDtos.CourseDetailDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Public endpoints: catalog, course page, certificate verification. */
@RestController
public class CourseController {

    private final CourseService courseService;
    private final CertificateService certificateService;

    public CourseController(CourseService courseService, CertificateService certificateService) {
        this.courseService = courseService;
        this.certificateService = certificateService;
    }

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    /** GET /api/courses?search=java&category=Programming&sort=popular&page=0&size=12 */
    @GetMapping("/api/courses")
    public PageResult<CourseSummary> catalog(@RequestParam(required = false) String search,
                                             @RequestParam(required = false) String category,
                                             @RequestParam(defaultValue = "title") String sort,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "12") int size) {
        return courseService.catalog(search, category, sort, page, size);
    }

    @GetMapping("/api/courses/categories")
    public List<String> categories() {
        return courseService.categories();
    }

    @GetMapping("/api/courses/{id}")
    public CourseDetailDto detail(@PathVariable long id) {
        return courseService.detail(id);
    }

    @GetMapping("/api/certificates/verify/{code}")
    public CertificateDto verify(@PathVariable String code) {
        return certificateService.verify(code);
    }
}
