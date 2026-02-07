package org.example.stylehub.web;

import org.example.stylehub.offer.OfferService;
import org.example.stylehub.product.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    private final ProductService productService;
    private final OfferService offerService;

    public PageController(ProductService productService, OfferService offerService) {
        this.productService = productService;
        this.offerService = offerService;
    }

    @GetMapping({"/", "/index.html"})
    public String home(Model model) {
        return "index";
    }

    @GetMapping({"/women", "/women.html"})
    public String women(Model model) {
        model.addAttribute("products", productService.findByCategory("Women"));
        return "women";
    }

    @GetMapping({"/men", "/men.html"})
    public String men(Model model) {
        model.addAttribute("products", productService.findByCategory("Men"));
        return "men";
    }

    @GetMapping({"/accessories", "/accessories.html"})
    public String accessories(Model model) {
        model.addAttribute("products", productService.findByCategory("Accessories"));
        return "accessories";
    }

    @GetMapping({"/offers", "/offers.html"})
    public String offers(Model model) {
        model.addAttribute("offers", offerService.findAll());
        return "offers";
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard(Model model) {
        return "admindashbord";
    }
}

