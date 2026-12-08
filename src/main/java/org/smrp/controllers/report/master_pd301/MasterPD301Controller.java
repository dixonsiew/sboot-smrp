package org.smrp.controllers.report.master_pd301;

import java.util.*;

import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;

import org.smrp.Utils;
import org.smrp.controllers.report.Master;
import org.smrp.models.CustomUserDetails;
import org.smrp.models.Pager;
import org.smrp.services.ReportService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.mongodb.client.model.Filters;
import com.mongodb.reactivestreams.client.*;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;


@Tag(name = "Report/MasterPD301") 
@SecurityRequirement(name = "BearerAuth")
@RestController
@RequestMapping("/api/master-pd301")
public class MasterPD301Controller extends Master {
    
    private final MongoClient mongoClient;
    private final String mongodbPrefix;
    private final String facilityCode;

    public MasterPD301Controller(
        MongoClient mongoClient,
        @Value("${mongodb.prefix}") String mongodbPrefix,
        @Value("${facilityCode}") String facilityCode,
        ReportService reportService
    ) {
        super(reportService);
        this.mongoClient = mongoClient;
        this.mongodbPrefix = mongodbPrefix;
        this.facilityCode = facilityCode;
    }

    @GetMapping("/export/rpt2")
    public Mono<ResponseEntity<?>> jsonrh101(
        @RequestParam(name = "datefrom", defaultValue = "2023-01-01") String datefrom,
        @RequestParam(name = "dateto", defaultValue = "2024-01-01") String dateto,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        String username = userDetails.getUsername();
        MongoCollection<Document> col = getCollection(username, "1");

        String[] dt1 = datefrom.split("-");
        String[] dt2 = dateto.split("-");
        String ds1 = String.format("%s%s%s", dt1[2], dt1[1], dt1[0]);
        String ds2 = String.format("%s%s%s", dt2[2], dt2[1], dt2[0]);
        String filename = String.format("%s_%s_%s_RH301.json", facilityCode, ds1, ds2);

        return Flux.from(col.find())
            .collectList()
            .flatMap(ls -> {
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("filename", filename);
                data.put("dischargeFrom", datefrom);
                data.put("dischargeTo", dateto);
                data.put("refServiceTypeCode", "02");
                data.put("facilityCode", facilityCode);
                
                if (ls.isEmpty()) {
                    data.put("forms", List.of());
                    return Mono.just(send(data, filename));
                }

                List<Document> lr = Utils.processDoc(ls);
                Mono<List<Map<String, Object>>> monols = Flux.fromIterable(lr)
                    .flatMapSequential(this::getFormsRpt2)
                    .collectList();
                return monols.flatMap(forms -> {
                    data.put("forms", forms);
                    return Mono.just(send(data, filename));
                });
            });
    }

    @GetMapping("/export/rpt1")
    public Mono<ResponseEntity<?>> jsonpd101(
        @RequestParam(name = "datefrom", defaultValue = "2023-01-01") String datefrom,
        @RequestParam(name = "dateto", defaultValue = "2024-01-01") String dateto,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        String username = userDetails.getUsername();
        MongoCollection<Document> col = getCollection(username, "0");

        String[] dt1 = datefrom.split("-");
        String[] dt2 = dateto.split("-");
        String ds1 = String.format("%s%s%s", dt1[2], dt1[1], dt1[0]);
        String ds2 = String.format("%s%s%s", dt2[2], dt2[1], dt2[0]);
        String filename = String.format("%s_%s_%s_PD301.json", facilityCode, ds1, ds2);

        return Flux.from(col.find())
            .collectList()
            .flatMap(ls -> {
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("filename", filename);
                data.put("dischargeFrom", datefrom);
                data.put("dischargeTo", dateto);
                data.put("refServiceTypeCode", "01");
                data.put("facilityCode", facilityCode);

                if (ls.isEmpty()) {
                    data.put("forms", List.of());
                    return Mono.just(send(data, filename));
                }

                List<Document> lr = Utils.processDoc(ls);
                Mono<List<Map<String, Object>>> monols = Flux.fromIterable(lr)
                    .flatMapSequential(this::getFormsRpt1)
                    .collectList();
                return monols.flatMap(forms -> {
                    data.put("forms", forms);
                    return Mono.just(send(data, filename));
                });
            });
    }

    @GetMapping(value = "/export/rpt1/xlsx", produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    public Mono<ResponseEntity<?>> xlsx(
        @RequestParam(name = "vt", defaultValue = "0") String vt,
        @RequestParam(name = "datefrom", defaultValue = "2023-01-01") String datefrom,
        @RequestParam(name = "dateto", defaultValue = "2024-01-01") String dateto,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        String username = userDetails.getUsername();
        MongoCollection<Document> col = getCollection(username, vt);

        String[] dt1 = datefrom.split("-");
        String[] dt2 = dateto.split("-");
        String ds1 = String.format("%s%s%s", dt1[2], dt1[1], dt1[0]);
        String ds2 = String.format("%s%s%s", dt2[2], dt2[1], dt2[0]);
        String pf = "0".equals(vt) ? "PD301" : "RH301";
        String filename = String.format("%s_%s_%s_%s.xlsx", facilityCode, ds1, ds2, pf);

        return Flux.from(col.find())
            .collectList()
            .flatMap(ls -> {
                try {
                    List<Document> lr = Utils.processDoc(ls);
                    byte[] bx = Utils.getXlsx(ColMap.COLUMN_MAP, lr);
                    return Mono.just(send(bx, filename))
                        .subscribeOn(Schedulers.boundedElastic());
                } catch (Exception e) {
                    return Mono.error(new RuntimeException(e));
                }
            });
    }

    @GetMapping("/rpt1")
    public Mono<ResponseEntity<Map<String, Object>>> list(
        @RequestParam(name = "_page", defaultValue = "1") Integer page,
        @RequestParam(name = "_limit", defaultValue = "10") Integer limit,
        @RequestParam(name = "vt", defaultValue = "0") String vt,
        @RequestParam(name = "datefrom", defaultValue = "") String datefrom,
        @RequestParam(name = "dateto", defaultValue = "") String dateto,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        String username = userDetails.getUsername();
        MongoDatabase db = getDb(vt);
        MongoCollection<Document> col = db.getCollection(String.format("__%s__", username));
        MongoCollection<Document> col2 = db.getCollection(String.format("__%s-q__", username));
        return Mono.from(col.countDocuments())
            .flatMap(total -> {
                return Flux.from(col2.find())
                    .collectList()
                    .flatMap(ld -> {
                        final String dateFrom = !ld.isEmpty() ? ld.get(0).getString("datefrom") : datefrom;
                        final String dateTo = !ld.isEmpty() ? ld.get(0).getString("dateto") : dateto;

                        Pager pg = Pager.from(total, page, limit);
                        return Flux.from(col.find().skip(pg.getLowerBound()).limit(pg.getPageSize()))
                            .collectList()
                            .flatMap(ls -> {
                                List<Document> lr = Utils.processDoc(ls);
                                Map<String, Object> result = new LinkedHashMap<>();
                                result.put("columnmaps", ColMap.COLUMN_MAP);
                                result.put("total_count", total);
                                result.put("total_page", pg.getTotalPages());
                                result.put("page", pg.getPageNum());
                                result.put("data", lr);
                                result.put("datefrom", dateFrom);
                                result.put("dateto", dateTo);
                                return Mono.just(ResponseEntity.ok(result));
                            });
                    });
            });
    }

    @GetMapping("/rpt1/{id}")
    public Mono<ResponseEntity<?>> edit(
        @PathVariable String id,
        @RequestParam(name = "vt", defaultValue = "0") String vt,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        String username = userDetails.getUsername();
        MongoCollection<Document> col = getCollection(username, vt);
        try {
            ObjectId objectId = new ObjectId(id);
            Bson filter = Filters.eq("_id", objectId);
            return Mono.from(col.find(filter).first())
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found")))
                .flatMap(doc -> {
                    doc.put("_id", doc.getObjectId("_id").toString());
                    return Mono.just(ResponseEntity.ok(doc));
                });
        } catch (Exception e) {
            return Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found"));
        }
    }

    @PutMapping ("/rpt1/{id}")
    public Mono<ResponseEntity<?>> update(
        String id,
        @RequestParam(name = "vt", defaultValue = "0") String vt,
        @RequestBody Map<String, Object> data,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        String username = userDetails.getUsername();
        MongoCollection<Document> col = getCollection(username, vt);
        ObjectId objectId = new ObjectId(id);
        Bson filter = Filters.eq("_id", objectId);
        data.put("_id", objectId);
        Document updateData = new Document("$set", data);
        ResponseEntity<?> response = ResponseEntity.ok(Map.of("success", 1));
        return Mono.from(col.findOneAndUpdate(filter, updateData))
            .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found")))
            .flatMap(doc -> Mono.just(response));
    }

    private Mono<Map<String, Object>> getFormsRpt2(Document doc) {
        return getData(doc).map(md -> {
            Map<String, Object> person = new LinkedHashMap<>();
            person.put("refPersonTitleCode", md.get("refPersonTitleCode"));
            person.put("fullName", Utils.getStr(doc.get("PATIENT_NAME")));
            person.put("refIdentificationTypeCode", md.get("refIdentificationTypeCode"));
            person.put("identificationNo", Utils.getStr(doc.get("DOCUMENT_NUMBER")));
            person.put("refAddressTypeCode", "C");
            person.put("street1", Utils.getStr(doc.get("STREET1")));
            person.put("street2", Utils.getStr(doc.get("STREET2")));
            person.put("refCityCode", md.get("refCityCode"));
            person.put("refPostCode", Utils.getStr(doc.get("POSTCODE")));
            person.put("refStateCode", md.get("refStateCode"));
            person.put("refCountryCode", md.get("refCitizenshipCode"));
            person.put("refContactTypeCode", "02");
            person.put("contactInfo", Utils.getStr(doc.get("HOME_PHONE")));

            Map<String, Object> nok = new LinkedHashMap<>();
            nok.put("refPersonTitleCode", md.get("refPersonTitleCode"));
            nok.put("fullName", Utils.getStr(doc.get("PATIENT_NOK_NAME")));
            nok.put("refIdentificationTypeCode", md.get("refIdentificationTypeCodeNOK"));
            nok.put("identificationNo", Utils.getStr(doc.get("NOK_ID")));
            nok.put("refAddressTypeCode", "C");
            nok.put("street1", Utils.getStr(doc.get("NOK_STREET1")));
            nok.put("street2", Utils.getStr(doc.get("NOK_STREET2")));
            nok.put("refCityCode", md.get("refCityCodeNOK"));
            nok.put("refPostCode", Utils.getStr(doc.get("NOK_POSTCODE")));
            nok.put("refStateCode", md.get("refStateCodeNOK"));
            nok.put("refCountryCode", md.get("refCitizenshipCodeNOK"));
            nok.put("refContactTypeCode", "02");
            nok.put("contactInfo", Utils.getStr(doc.get("NOK_MOBILE_PHONE")));

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("rn", Utils.getStr(doc.get("ACCOUNT_NO")));
            m.put("mrn", Utils.getStr(doc.get("PRN")));
            m.put("eventDate", String.format("%s %s:00",
                    doc.get("REGISTRATION_DATE"),
                    doc.get("REGISTRATION_TIME")));
            m.put("isPoliceCase", "00");
            m.put("internalReferral", "false");
            m.put("refReferralSourceCode", md.get("refReferralSourceCode"));
            m.put("refGenderCode", md.get("refGenderCode"));
            m.put("dob", Utils.getStr(doc.get("DOB")));
            m.put("refMaritalStatusCode", md.get("refMaritalStatusCode"));
            m.put("refReligionCode", md.get("refReligionCode"));
            m.put("refCitizenshipCode", md.get("refCitizenshipCode"));
            m.put("refEthnicCode", md.get("refEthnicCode"));
            m.put("height", Utils.getNum(Utils.getStr(doc.get("HEIGHT"))));
            m.put("weight", Utils.getNum(Utils.getStr(doc.get("WEIGHT"))));
            m.put("refForeignerOriginCountryCode", md.get("refForeignerOriginCountryCode"));
            m.put("refForeignerResidenceCountryCode", md.get("refForeignerResidenceCountryCode"));
            m.put("refPersonCategoryCode", md.get("refPersonCategoryCode"));
            m.put("refRelationshipCode", md.get("refRelationshipCode"));
            m.put("totalDurationDay", "0");
            m.put("admissionDate", String.format("%s %s:00",
                    doc.get("ADMISSION_DATE"),
                    doc.get("ADMISSION_TIME")));
            m.put("refDischargeTypeCode", md.get("refDischargeTypeCode"));
            m.put("dischargeDateTime", String.format("%s %s:00", 
                    doc.get("DISCHARGE_DATE"),
                    doc.get("DISCHARGE_TIME")));
            m.put("refDischargeOfficerTypeCode", "02");
            m.put("mmc", "00");
            m.put("refDiagnosisItemTypeCode", md.get("refDiagnosisItemTypeCode"));
            m.put("description", Utils.getStr(doc.get("ICD10_DESCRIPTION")));
            m.put("refIcd10Main", Utils.getStr(doc.get("ICD10_CODE")));
            m.put("person", person);
            m.put("nextOfKins", nok);

            return m;
        });
    }

    private Mono<Map<String, Object>> getFormsRpt1(Document doc) {
        return getData(doc).map(md -> {
            Map<String, Object> person = new LinkedHashMap<>();
            person.put("refPersonTitleCode", md.get("refPersonTitleCode"));
            person.put("fullName", Utils.getStr(doc.get("PATIENT_NAME")));
            person.put("refIdentificationTypeCode", md.get("refIdentificationTypeCode"));
            person.put("identificationNo", Utils.getStr(doc.get("DOCUMENT_NUMBER")));
            person.put("refAddressTypeCode", "C");
            person.put("street1", Utils.getStr(doc.get("STREET1")));
            person.put("street2", Utils.getStr(doc.get("STREET2")));
            person.put("refCityCode", md.get("refCityCode"));
            person.put("refPostCode", Utils.getStr(doc.get("POSTCODE")));
            person.put("refStateCode", md.get("refStateCode"));
            person.put("refCountryCode", md.get("refCitizenshipCode"));
            person.put("refContactTypeCode", "02");
            person.put("contactInfo", Utils.getStr(doc.get("HOME_PHONE")));

            Map<String, Object> nok = new LinkedHashMap<>();
            nok.put("refPersonTitleCode", md.get("refPersonTitleCodeNOK"));
            nok.put("fullName", Utils.getStr(doc.get("PATIENT_NOK_NAME")));
            nok.put("refIdentificationTypeCode", md.get("refIdentificationTypeCodeNOK"));
            nok.put("identificationNo", Utils.getStr(doc.get("NOK_ID")));
            nok.put("refAddressTypeCode", "C");
            nok.put("street1", Utils.getStr(doc.get("NOK_STREET1")));
            nok.put("street2", Utils.getStr(doc.get("NOK_STREET2")));
            nok.put("refCityCode", md.get("refCityCodeNOK"));
            nok.put("refPostCode", Utils.getStr(doc.get("NOK_POSTCODE")));
            nok.put("refStateCode", md.get("refStateCodeNOK"));
            nok.put("refCountryCode", md.get("refCitizenshipCodeNOK"));
            nok.put("refContactTypeCode", "02");
            nok.put("contactInfo", Utils.getStr(doc.get("NOK_MOBILE_PHONE")));

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("rn", Utils.getStr(doc.get("ACCOUNT_NO")));
            m.put("mrn", Utils.getStr(doc.get("PRN")));
            m.put("eventDate", String.format("%s %s:00", 
                    doc.get("REGISTRATION_DATE"),
                    doc.get("REGISTRATION_TIME")));
            m.put("isPoliceCase", "02");
            m.put("internalReferral", "false");
            m.put("refReferralSourceCode", md.get("refReferralSourceCode"));
            m.put("refGenderCode", md.get("refGenderCode"));
            m.put("dob", Utils.getStr(doc.get("DOB")));
            m.put("refMaritalStatusCode", md.get("refMaritalStatusCode"));
            m.put("refReligionCode", md.get("refReligionCode"));
            m.put("refCitizenshipCode", md.get("refCitizenshipCode"));
            m.put("refEthnicCode", md.get("refEthnicCode"));
            m.put("height", Utils.getNum(Utils.getStr(doc.get("HEIGHT"))));
            m.put("weight", Utils.getNum(Utils.getStr(doc.get("WEIGHT"))));
            m.put("refForeignerOriginCountryCode", md.get("refForeignerOriginCountryCode"));
            m.put("refForeignerResidenceCountryCode", md.get("refForeignerResidenceCountryCode"));
            m.put("refPersonCategoryCode", md.get("refPersonCategoryCode"));
            m.put("refRelationshipCode", md.get("refRelationshipCode"));
            m.put("totalDurationDay", "0");
            m.put("refWardTransitionTypeCode", "A");
            m.put("wardDateTime", String.format("%s %s:00", 
                    doc.get("ADMISSION_DATE"),
                    doc.get("ADMISSION_TIME")));
            m.put("wardCode", Utils.getStr(doc.get("WARD_NO")));
            m.put("refDisciplineCode", md.get("refDisciplineCode"));
            m.put("refSpecialityCode", md.get("refDisciplineCode"));
            m.put("refSubSpecialityCode", md.get("refDisciplineCode"));
            m.put("refWardClassCode", md.get("refWardClassCode"));
            m.put("refWardCategoryCode", "00");
            m.put("refDischargeTypeCode", md.get("refDischargeTypeCode"));
            m.put("dischargeDateTime", String.format("%s %s:00", 
                    doc.get("DISCHARGE_DATE"),
                    doc.get("DISCHARGE_TIME")));
            m.put("refDischargeOfficerTypeCode", "02");
            m.put("mmc", "00");
            m.put("refDiagnosisItemTypeCode", md.get("refDiagnosisItemTypeCode"));
            m.put("description", Utils.getStr(doc.get("ICD10_DESCRIPTION")));
            m.put("refIcd10Main", Utils.getStr(doc.get("ICD10_CODE")));
            m.put("person", person);
            m.put("nextOfKins", nok);

            return m;
        });
    }

    private MongoCollection<Document> getCollection(String username, String vt) {
        String s = String.format("__%s__", username);
        MongoDatabase db = getDb(vt);
        return db.getCollection(s);
    }

    private MongoDatabase getDb(String vt) {
        String suffix = "prod".equals(mongodbPrefix) ? "_prod" : "";
        MongoDatabase db;
        if ("0".equals(vt)) {
            String s = String.format("master_pd301%s", suffix);
            db = mongoClient.getDatabase(s);
        } else {
            String s = String.format("master_rh301%s", suffix);
            db = mongoClient.getDatabase(s);
        }

        return db;
    }
}
