package com.youthhousing.housingsupport.api;

import com.youthhousing.housingsupport.application.HousingSupportService;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/** 검토용 HTTP 계약을 실제 MVC 서비스에 연결합니다. */
@RestController
@Profile("!api-contract")
public class HousingSupportApiController extends HousingSupportController {
    public HousingSupportApiController(HousingSupportService service) {
        super(service);
    }
}
