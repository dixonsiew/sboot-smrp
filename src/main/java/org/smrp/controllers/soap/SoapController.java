package org.smrp.controllers.soap;

import java.util.List;

import org.smrp.controllers.soap.models.Continent;
import org.smrp.controllers.soap.models.CountryCodeAndName;
import org.smrp.services.SoapService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

import reactor.core.publisher.Mono;


@Tag(name = "Soap")
@SecurityRequirements({})
@RestController
@RequestMapping("/soap")
public class SoapController {
    
    private final SoapService soapService;

    public SoapController(SoapService soapService) {
        this.soapService = soapService;
    }

    @GetMapping("/countryCodeAndNames")
    public Mono<ResponseEntity<List<CountryCodeAndName>>> getCountryCodeAndNames() {
        return soapService.getCountryCodeAndNames();
    }

    @GetMapping("/continents")
    public Mono<ResponseEntity<List<Continent>>> getContinents() {
        return soapService.getContinents();
    }

    @GetMapping(value = "/numberToWords/{number}", produces = MediaType.TEXT_PLAIN_VALUE)
    public Mono<ResponseEntity<String>> numberToWords(@PathVariable String number) {
        return soapService.getNumberToWords(number);
    }
}
