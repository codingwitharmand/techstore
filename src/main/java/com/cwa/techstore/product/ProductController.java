package com.cwa.techstore.product;

import com.cwa.techstore.common.Flash;
import com.cwa.techstore.common.PageLinks;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Year;
import java.util.Map;

@Controller
@RequestMapping("/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) ProductType type,
                       @RequestParam(defaultValue = "NEWEST") ProductSort sort,
                       @RequestParam(defaultValue = "0") int page,
                       HttpServletRequest request,
                       Model model) {
        Map<ProductType, Long> counts = productService.countByType();
        model.addAttribute("products", productService.search(q, type, sort, page));
        model.addAttribute("typeCounts", counts);
        model.addAttribute("totalCount", counts.values().stream().mapToLong(Long::longValue).sum());
        model.addAttribute("q", q);
        model.addAttribute("type", type);
        model.addAttribute("sort", sort);
        model.addAttribute("types", ProductType.values());
        model.addAttribute("sorts", ProductSort.values());
        model.addAttribute("pageBaseUrl", PageLinks.baseUrl(request));
        return "products/list";
    }

    @GetMapping("/new")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public String newForm(Model model) {
        return form(model, new ProductForm(), null);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public String create(@Valid @ModelAttribute("product") ProductForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        checkYear(form, result);
        if (result.hasErrors()) {
            return form(model, form, null);
        }
        Product product = productService.create(form);
        Flash.success(redirect, product.getDisplayName() + " was added.");
        return "redirect:/products";
    }

    @GetMapping("/{id}/edit")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public String editForm(@PathVariable Long id, Model model) {
        Product product = productService.get(id);
        return form(model, ProductForm.from(product), product);
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("product") ProductForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        Product existing = productService.get(id);
        checkYear(form, result);
        if (result.hasErrors()) {
            return form(model, form, existing);
        }
        Product product = productService.update(id, form);
        Flash.success(redirect, product.getDisplayName() + " was updated.");
        return "redirect:/products";
    }

    @PostMapping("/{id}/delete")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        Product product = productService.delete(id);
        Flash.success(redirect, product.getDisplayName() + " was deleted.");
        return "redirect:/products";
    }

    private String form(Model model, ProductForm form, Product existing) {
        model.addAttribute("product", form);
        model.addAttribute("existing", existing);
        model.addAttribute("types", ProductType.values());
        model.addAttribute("minYear", ProductForm.MIN_YEAR);
        model.addAttribute("maxYear", maxYear());
        return "products/form";
    }

    private static void checkYear(ProductForm form, BindingResult result) {
        if (form.getYear() != null && form.getYear() > maxYear()) {
            result.rejectValue("year", "year.future", "Year can not be later than " + maxYear());
        }
    }

    private static int maxYear() {
        return Year.now().getValue() + 1;
    }
}
