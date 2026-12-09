package org.smrp.services;

import java.io.StringReader;
import java.util.List;

import org.smrp.controllers.soap.models.Continent;
import org.smrp.controllers.soap.models.CountryCodeAndName;
import org.smrp.controllers.soap.models.SoapCCNEnvelope;
import org.smrp.controllers.soap.models.SoapContinentEnvelope;
import org.smrp.controllers.soap.models.SoapN2WEnvelope;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.Unmarshaller;
import reactor.core.publisher.Mono;


@Service
public class SoapService {
    
    private final WebClient webClient;
    private final JAXBContext contextCCN;
    private final JAXBContext contextContinent;
    private final JAXBContext contextNumberToWords;
    
    public SoapService(WebClient.Builder builder) throws Exception {
        this.webClient = builder.build();
        this.contextCCN = JAXBContext.newInstance(SoapCCNEnvelope.class);
        this.contextContinent = JAXBContext.newInstance(SoapContinentEnvelope.class);
        this.contextNumberToWords = JAXBContext.newInstance(SoapN2WEnvelope.class);
    }

    public Mono<ResponseEntity<List<CountryCodeAndName>>> getCountryCodeAndNames() {
        String s = """
            <x:Envelope
                xmlns:x="http://schemas.xmlsoap.org/soap/envelope/"
                xmlns:cou="https://soap-service-free.mock.beeceptor.com/CountryInfoService">
                <x:Header/>
                <x:Body>
                    <cou:ListOfCountryNamesByName/>
                </x:Body>
            </x:Envelope>
        """;
        Mono<String> response = webClient.post()
            .uri("https://soap-service-free.mock.beeceptor.com/CountryInfoService.wso")
            .header("Content-Type", "text/xml; charset=utf-8")
            .header("SOAPAction", "https://soap-service-free.mock.beeceptor.com/CountryInfoService.wso/ListOfCountryNamesByName")
            .bodyValue(s)
            .retrieve()
            .bodyToMono(String.class);
        return response.flatMap(x -> {
            try {
                Unmarshaller unmarshaller = contextCCN.createUnmarshaller();
                SoapCCNEnvelope envelope = (SoapCCNEnvelope) unmarshaller.unmarshal(new StringReader(x));
                List<CountryCodeAndName> result = envelope.getBody()
                    .getListOfCountryNamesByNameResponse()
                    .getListOfCountryNamesByNameResult()
                    .getCountryCodeAndNames();
                return Mono.just(ResponseEntity.ok(result));
            } catch (Exception e) {
                return Mono.error(e);
            }
        });
    }

    public Mono<ResponseEntity<List<Continent>>> getContinents() {
        String s = """
            <x:Envelope
                xmlns:x="http://schemas.xmlsoap.org/soap/envelope/"
                xmlns:cou="https://soap-service-free.mock.beeceptor.com/CountryInfoService">
                <x:Header/>
                <x:Body>
                    <cou:ListOfContinentsByName/>
                </x:Body>
            </x:Envelope>
        """;
        Mono<String> response = webClient.post()
            .uri("https://soap-service-free.mock.beeceptor.com/CountryInfoService.wso")
            .header("Content-Type", "text/xml; charset=utf-8")
            .header("SOAPAction", "https://soap-service-free.mock.beeceptor.com/CountryInfoService.wso/ListOfContinentsByName")
            .bodyValue(s)
            .retrieve()
            .bodyToMono(String.class);
        return response.flatMap(x -> {
            try {
                Unmarshaller unmarshaller = contextContinent.createUnmarshaller();
                SoapContinentEnvelope envelope = (SoapContinentEnvelope) unmarshaller.unmarshal(new StringReader(x));
                List<Continent> result = envelope.getBody()
                    .getListOfContinentsByNameResponse()
                    .getListOfContinentsByNameResult()
                    .getContinents();
                return Mono.just(ResponseEntity.ok(result));
            } catch (Exception e) {
                return Mono.error(e);
            }
        });
    }

    public Mono<ResponseEntity<String>> getNumberToWords(String number) {
        String s = """
            <x:Envelope
                xmlns:x="http://schemas.xmlsoap.org/soap/envelope/"
                xmlns:web="http://www.dataaccess.com/webservicesserver/">
                <x:Header/>
                <x:Body>
                    <web:NumberToWords>
                        <web:ubiNum>%s</web:ubiNum>
                    </web:NumberToWords>
                </x:Body>
            </x:Envelope>
        """.formatted(number);
        Mono<String> response = webClient.post()
            .uri("https://www.dataaccess.com/webservicesserver/numberconversion.wso")
            .header("Content-Type", "text/xml; charset=utf-8")
            .header("SOAPAction", "")
            .bodyValue(s)
            .retrieve()
            .bodyToMono(String.class);
        return response.flatMap(x -> {
            try {
                Unmarshaller unmarshaller = contextNumberToWords.createUnmarshaller();
                SoapN2WEnvelope envelope = (SoapN2WEnvelope) unmarshaller.unmarshal(new StringReader(x));
                String result = envelope.getBody()
                    .getNumberToWordsResponse()
                    .getNumberToWordsResult();
                return Mono.just(ResponseEntity.ok(result));
            } catch (Exception e) {
                return Mono.error(e);
            }
        });
    }
}
