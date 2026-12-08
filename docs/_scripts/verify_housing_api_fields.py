#!/usr/bin/env python3
"""Bounded read-only verification across all 10 housing MVP external APIs (15+ operations).

Loads .env automatically when environment variables are absent.
Never persists, prints, or logs API keys, signed URLs, raw response bodies, or raw error bodies.
"""
from __future__ import annotations

import argparse
import datetime
import json
import os
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path
from urllib.parse import unquote, urlencode

ROOT = Path(__file__).resolve().parents[2]
LEGACY_RAW = ROOT / "docs/_legacy"

SWAGGER_MAP = {
    "15126472": "docs/_legacy/feat1-market-expense/evidence/raw/2026-11-30_data-go-kr-swagger/15126472.swagger.json",
    "15126473": "docs/_legacy/feat1-market-expense/evidence/raw/2026-11-30_data-go-kr-swagger/15126473.swagger.json",
    "15126474": "docs/_legacy/feat1-market-expense/evidence/raw/2026-11-30_data-go-kr-swagger/15126474.swagger.json",
    "15126475": "docs/_legacy/feat1-market-expense/evidence/raw/2026-11-30_data-go-kr-swagger/15126475.swagger.json",
    "15134735": "docs/_legacy/feat1-market-expense/evidence/raw/2026-11-30_data-go-kr-swagger/15134735.swagger.json",
    "15090532": "docs/_legacy/feat2-housing-support/evidence/raw/2026-11-30_data-go-kr-swagger/15090532.swagger.json",
    "15108347": "docs/_legacy/feat2-housing-support/evidence/raw/2026-11-30_data-go-kr-swagger/15108347.swagger.json",
    "15108420": "docs/_legacy/feat2-housing-support/evidence/raw/2026-11-30_data-go-kr-swagger/15108420.swagger.json",
}

OPERATIONS = [
    {
        "id": "15126473",
        "name": "국토부 연립다세대 전월세",
        "operation": "getRTMSDataSvcRHRent",
        "kind": "DATA_GO",
        "endpoint": "https://apis.data.go.kr/1613000/RTMSDataSvcRHRent/getRTMSDataSvcRHRent",
        "portal": "https://www.data.go.kr/data/15126473/openapi.do",
        "required": [
            "sggCd", "umdNm", "jibun", "mhouseNm", "houseType", "excluUseAr",
            "floor", "buildYear", "dealYear", "dealMonth", "dealDay",
            "deposit", "monthlyRent", "contractType", "contractTerm",
            "preDeposit", "preMonthlyRent", "useRRRight",
        ],
    },
    {
        "id": "15126475",
        "name": "국토부 오피스텔 전월세",
        "operation": "getRTMSDataSvcOffiRent",
        "kind": "DATA_GO",
        "endpoint": "https://apis.data.go.kr/1613000/RTMSDataSvcOffiRent/getRTMSDataSvcOffiRent",
        "portal": "https://www.data.go.kr/data/15126475/openapi.do",
        "required": [
            "sggCd", "sggNm", "umdNm", "jibun", "offiNm", "excluUseAr",
            "floor", "buildYear", "dealYear", "dealMonth", "dealDay",
            "deposit", "monthlyRent", "contractType", "contractTerm",
            "preDeposit", "preMonthlyRent", "useRRRight",
        ],
    },
    {
        "id": "15126472",
        "name": "국토부 단독/다가구 전월세",
        "operation": "getRTMSDataSvcSHRent",
        "kind": "DATA_GO",
        "endpoint": "https://apis.data.go.kr/1613000/RTMSDataSvcSHRent/getRTMSDataSvcSHRent",
        "portal": "https://www.data.go.kr/data/15126472/openapi.do",
        "required": [
            "sggCd", "umdNm", "totalFloorAr", "buildYear", "dealYear",
            "dealMonth", "dealDay", "deposit", "monthlyRent",
            "contractType", "contractTerm", "preDeposit", "preMonthlyRent", "useRRRight",
        ],
    },
    {
        "id": "15126474",
        "name": "국토부 아파트 전월세",
        "operation": "getRTMSDataSvcAptRent",
        "kind": "DATA_GO",
        "endpoint": "https://apis.data.go.kr/1613000/RTMSDataSvcAptRent/getRTMSDataSvcAptRent",
        "portal": "https://www.data.go.kr/data/15126474/openapi.do",
        "required": [
            "sggCd", "umdNm", "jibun", "aptNm", "excluUseAr",
            "floor", "buildYear", "dealYear", "dealMonth", "dealDay",
            "deposit", "monthlyRent", "contractType", "contractTerm",
            "preDeposit", "preMonthlyRent", "useRRRight",
        ],
    },
    {
        "id": "15134735",
        "name": "건축HUB 표제부",
        "operation": "getBrTitleInfo",
        "kind": "DATA_GO",
        "endpoint": "https://apis.data.go.kr/1613000/BldRgstHubService/getBrTitleInfo",
        "portal": "https://www.data.go.kr/data/15134735/openapi.do",
        "required": [
            "mgmBldrgstPk", "sigunguCd", "bjdongCd", "platGbCd", "bun", "ji",
            "bldNm", "platPlc", "newPlatPlc", "mainPurpsCd", "mainPurpsCdNm",
            "etcPurps", "strctCdNm", "useAprDay", "grndFlrCnt", "ugrndFlrCnt",
            "hhldCnt", "fmlyCnt", "hoCnt", "totArea", "platArea", "archArea",
        ],
    },
    {
        "id": "15134735",
        "name": "건축HUB 총괄표제부",
        "operation": "getBrRecapTitleInfo",
        "kind": "DATA_GO",
        "endpoint": "https://apis.data.go.kr/1613000/BldRgstHubService/getBrRecapTitleInfo",
        "portal": "https://www.data.go.kr/data/15134735/openapi.do",
        "required": [
            "mgmBldrgstPk", "sigunguCd", "bjdongCd", "bldNm", "mainPurpsCdNm",
            "useAprDay", "hhldCnt", "totArea", "platArea",
        ],
    },
    {
        "id": "15134735",
        "name": "건축HUB 전유공용면적",
        "operation": "getBrExposPubuseAreaInfo",
        "kind": "DATA_GO",
        "endpoint": "https://apis.data.go.kr/1613000/BldRgstHubService/getBrExposPubuseAreaInfo",
        "portal": "https://www.data.go.kr/data/15134735/openapi.do",
        "required": [
            "mgmBldrgstPk", "dongNm", "hoNm", "flrNo", "exposPubuseGbCdNm",
            "mainPurpsCdNm", "area",
        ],
    },
    {
        "id": "15108347",
        "name": "복지로 지자체 목록",
        "operation": "LcgvWelfarelist",
        "kind": "DATA_GO",
        "endpoint": "https://apis.data.go.kr/B554287/LocalGovernmentWelfareInformations/LcgvWelfarelist",
        "portal": "https://www.data.go.kr/data/15108347/openapi.do",
        "required": [
            "servId", "servNm", "servDtlLink", "ctpvNm", "sggNm",
            "bizChrDeptNm", "lifeNmArray", "intrsThemaNmArray",
            "trgterIndvdlNmArray", "sprtCycNm", "srvPvsnNm", "aplyMtdNm",
            "inqNum", "lastModYmd",
        ],
    },
    {
        "id": "15108347",
        "name": "복지로 지자체 상세",
        "operation": "LcgvWelfaredetailed",
        "kind": "DATA_GO",
        "endpoint": "https://apis.data.go.kr/B554287/LocalGovernmentWelfareInformations/LcgvWelfaredetailed",
        "portal": "https://www.data.go.kr/data/15108347/openapi.do",
        "required": [
            "servId", "servDgst", "sprtTrgtCn", "slctCritCn", "alwServCn",
            "aplyMtdCn", "enfcBgngYmd", "enfcEndYmd", "lastModYmd",
            "inqplCtadrList", "baslawList", "basfrmList",
        ],
    },
    {
        "id": "15090532",
        "name": "복지로 중앙부처 목록",
        "operation": "NationalWelfarelistV001",
        "kind": "DATA_GO",
        "endpoint": "https://apis.data.go.kr/B554287/NationalWelfareInformationsV001/NationalWelfarelistV001",
        "portal": "https://www.data.go.kr/data/15090532/openapi.do",
        "required": [
            "servId", "servNm", "servDtlLink", "jurMnofNm", "jurOrgNm",
            "lifeArray", "trgterIndvdlArray", "intrsThemaArray", "onapPsbltYn",
            "rprsCtadr", "sprtCycNm", "srvPvsnNm", "svcfrstRegTs", "inqNum",
        ],
    },
    {
        "id": "15090532",
        "name": "복지로 중앙부처 상세",
        "operation": "NationalWelfaredetailedV001",
        "kind": "DATA_GO",
        "endpoint": "https://apis.data.go.kr/B554287/NationalWelfareInformationsV001/NationalWelfaredetailedV001",
        "portal": "https://www.data.go.kr/data/15090532/openapi.do",
        "required": [
            "servId", "wlfareInfoOutlCn", "tgtrDtlCn", "slctCritCn",
            "alwServCn", "crtrYr", "rprsCtadr", "applmetList",
            "basfrmList", "inqplCtadrList", "inqplHmpgReldList", "baslawList",
        ],
    },
    {
        "id": "15108420",
        "name": "마이홈 공공임대 모집공고",
        "operation": "rsdtRcritNtcList",
        "kind": "DATA_GO",
        "endpoint": "https://apis.data.go.kr/1613000/HWSPR02/rsdtRcritNtcList",
        "portal": "https://www.data.go.kr/data/15108420/openapi.do",
        "required": [
            "pblancId", "houseSn", "sttusNm", "pblancNm", "suplyInsttNm",
            "houseTyNm", "suplyTyNm", "rcritPblancDe", "przwnerPresnatnDe",
            "beginDe", "endDe", "brtcNm", "signguNm", "fullAdres", "pnu",
            "sumSuplyCo", "rentGtn", "mtRntchrg", "pcUrl", "mobileUrl", "url",
        ],
    },
    {
        "id": "15108420",
        "name": "마이홈 공공분양 모집공고",
        "operation": "ltRsdtRcritNtcList",
        "kind": "DATA_GO",
        "endpoint": "https://apis.data.go.kr/1613000/HWSPR02/ltRsdtRcritNtcList",
        "portal": "https://www.data.go.kr/data/15108420/openapi.do",
        "required": [
            "pblancId", "houseSn", "sttusNm", "pblancNm", "suplyInsttNm",
            "houseTyNm", "rcritPblancDe", "przwnerPresnatnDe",
            "beginDe", "endDe", "brtcNm", "signguNm", "fullAdres", "pnu",
            "sumSuplyCo", "pcUrl", "mobileUrl", "url",
        ],
    },
    {
        "id": "15077871",
        "name": "행안부 법정동코드",
        "operation": "getStanReginCdList",
        "kind": "DATA_GO",
        "endpoint": "https://apis.data.go.kr/1741000/StanReginCd/getStanReginCdList",
        "portal": "https://www.data.go.kr/data/15077871/openapi.do",
        "required": [
            "region_cd", "sido_cd", "sgg_cd", "umd_cd", "locatadd_nm", "locat_order",
        ],
    },
    {
        "id": "kakao",
        "name": "카카오 주소 검색",
        "operation": "address.json",
        "kind": "KAKAO",
        "endpoint": "https://dapi.kakao.com/v2/local/search/address.json",
        "portal": "https://developers.kakao.com/docs/latest/ko/local/dev-guide#address-coord",
        "required": [
            "b_code", "h_code", "region_1depth_name", "region_2depth_name",
            "region_3depth_name", "main_address_no", "sub_address_no", "mountain_yn",
        ],
    },
    {
        "id": "kakao",
        "name": "카카오 키워드 검색",
        "operation": "keyword.json",
        "kind": "KAKAO",
        "endpoint": "https://dapi.kakao.com/v2/local/search/keyword.json",
        "portal": "https://developers.kakao.com/docs/latest/ko/local/dev-guide#search-by-keyword",
        "required": ["id", "place_name", "address_name", "road_address_name", "x", "y"],
    },
    {
        "id": "kakao",
        "name": "카카오 좌표→법정동",
        "operation": "coord2regioncode.json",
        "kind": "KAKAO",
        "endpoint": "https://dapi.kakao.com/v2/local/geo/coord2regioncode.json",
        "portal": "https://developers.kakao.com/docs/latest/ko/local/dev-guide#coord-to-district",
        "required": [
            "region_type", "code", "address_name",
            "region_1depth_name", "region_2depth_name", "region_3depth_name",
        ],
    },
]


def load_dotenv_into_environ() -> None:
    env_file = ROOT / ".env"
    if not env_file.is_file():
        return
    for raw_line in env_file.read_text(encoding="utf-8").splitlines():
        line = raw_line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, val = line.split("=", 1)
        key = key.strip()
        val = val.strip().strip('"').strip("'")
        if key and key not in os.environ and val:
            os.environ[key] = val


def swagger_meta(identifier: str) -> dict:
    rel = SWAGGER_MAP.get(identifier)
    if not rel:
        return {"swaggerVerified": False, "swaggerPath": None}
    path = ROOT / rel
    return {"swaggerVerified": path.is_file(), "swaggerPath": rel if path.is_file() else None}


def inspect_kakao(raw: bytes, operation: str, required: list[str]) -> dict:
    data = json.loads(raw)
    docs = data.get("documents") or []
    values: dict[str, str] = {}
    extra_notes: dict[str, object] = {"storesCoordinates": False}

    if operation == "address.json" and docs:
        first = docs[0]
        addr = first.get("address") or {}
        road = first.get("road_address") or {}
        for k, v in addr.items():
            values[k] = str(v or "")
        extra_notes["hasRoadAddress"] = bool(road)
        extra_notes["hasBuildingName"] = bool(road.get("building_name"))
        extra_notes["providesBuildingHubKeys"] = all(
            bool(values.get(k)) for k in ("b_code", "main_address_no", "mountain_yn")
        )
    elif operation == "keyword.json" and docs:
        for k, v in docs[0].items():
            values[k] = str(v or "")
    elif operation == "coord2regioncode.json" and docs:
        b_doc = next((d for d in docs if d.get("region_type") == "B"), docs[0])
        for k, v in b_doc.items():
            values[k] = str(v or "")
        extra_notes["hasLegalDongTypeB"] = any(d.get("region_type") == "B" for d in docs)

    return {
        "businessStatus": "SUCCESS" if docs else "EMPTY",
        "totalCount": (data.get("meta") or {}).get("total_count", len(docs)),
        "fields": {k: bool(values.get(k)) for k in required},
        "schemaNotes": extra_notes,
    }


def inspect_xml(raw: bytes, identifier: str, operation: str, required: list[str]) -> tuple[dict, str | None]:
    text = raw.decode("utf-8", "replace").strip()
    if text.startswith("{"):
        data = json.loads(text)
        if identifier == "15108420":
            response = data.get("response") or {}
            header = response.get("header") or {}
            body = response.get("body") or {}
            items = body.get("item") or []
            if isinstance(items, dict):
                items = [items]
            first = items[0] if items else {}
            return {
                "businessStatus": ("SUCCESS" if items else "EMPTY") if str(header.get("resultCode")) == "00" else "BUSINESS_ERROR",
                "totalCount": body.get("totalCount"),
                "fields": {k: any(k in item and item[k] not in (None, "") for item in items) for k in required},
                "schemaNotes": {"responseFormat": "JSON", "observedItemKeys": sorted(first) if isinstance(first, dict) else []},
            }, None
        header = (data.get("OpenAPI_ServiceResponse") or {}).get("cmmMsgHeader") or {}
        if header.get("returnReasonCode") == "30" or "NOT_REGISTERED" in str(header.get("errMsg", "")):
            return {
                "businessStatus": "KEY_NOT_SUBSCRIBED",
                "totalCount": None,
                "fields": {k: False for k in required},
                "schemaNotes": {"portalReasonCode": "30"},
            }, None
        return {
            "businessStatus": "BUSINESS_ERROR",
            "totalCount": None,
            "fields": {k: False for k in required},
            "schemaNotes": {},
        }, None

    root = ET.fromstring(raw)
    tag_counts: dict[str, int] = {}
    values: dict[str, str] = {}
    for el in root.iter():
        k = el.tag.rsplit("}", 1)[-1]
        tag_counts[k] = tag_counts.get(k, 0) + 1
        txt = "".join(el.itertext()).strip()
        if k not in values or (not values[k] and txt):
            values[k] = txt

    if values.get("returnReasonCode") == "30" or "NOT_REGISTERED" in values.get("errMsg", ""):
        return {
            "businessStatus": "KEY_NOT_SUBSCRIBED",
            "totalCount": None,
            "fields": {k: False for k in required},
            "schemaNotes": {"portalReasonCode": "30"},
        }, None

    code = values.get("resultCode", "")
    success = code in {"00", "0", "000", "0000", "NORMAL_SERVICE", "INFO-0"}
    total_raw = values.get("totalCount", "")
    total_count = int(total_raw) if total_raw.isdigit() else None
    has_records = bool(values.get("servId") or values.get("item") or tag_counts.get("item", 0) > 0 or tag_counts.get("servList", 0) > 0 or tag_counts.get("row", 0) > 0)
    fields_map = {k: bool(values.get(k) or tag_counts.get(k, 0) > 0) for k in required}

    notes: dict[str, object] = {}
    if identifier in ("15126473", "15126475", "15126472", "15126474"):
        dep_vals = [el.text.strip() for el in root.findall(".//deposit") if el.text]
        day_vals = [el.text.strip() for el in root.findall(".//dealDay") if el.text]
        mon_vals = [el.text.strip() for el in root.findall(".//dealMonth") if el.text]
        notes = {
            "externalIdPresent": any(tag_counts.get(k, 0) > 0 for k in ("dealId", "txId", "id", "seq")),
            "commaFormattedDeposit": any("," in v for v in dep_vals),
            "unpaddedDateParts": any(len(v) == 1 for v in day_vals + mon_vals),
            "observedTagCount": len({el.tag.rsplit("}", 1)[-1] for el in root.findall(".//item/*")}),
        }
    elif identifier in ("15108347", "15090532") and "list" in operation.lower():
        notes = {
            "servDtlLinkInList": bool(values.get("servDtlLink")),
        }
    elif identifier in ("15108347", "15090532"):
        notes = {
            "servDtlLinkInDetail": tag_counts.get("servDtlLink", 0) > 0,
            "applmetListCount": tag_counts.get("applmetList", 0),
            "basfrmListCount": tag_counts.get("basfrmList", 0),
            "inqplCtadrListCount": tag_counts.get("inqplCtadrList", 0),
            "inqplHmpgReldListCount": tag_counts.get("inqplHmpgReldList", 0),
            "baslawListCount": tag_counts.get("baslawList", 0),
        }

    selected_id = None
    if success:
        for sl in root.findall(".//servList"):
            nm = sl.findtext("servNm") or ""
            sid = sl.findtext("servId")
            if "월세" in nm and sid:
                selected_id = sid
                break
        if not selected_id:
            selected_id = values.get("servId")

    return {
        "businessStatus": ("SUCCESS" if has_records else "EMPTY") if success else "BUSINESS_ERROR",
        "totalCount": total_count,
        "fields": fields_map,
        "schemaNotes": notes,
    }, selected_id


def call_operation(item: dict, params: dict, sample_label: str | None = None) -> tuple[dict, str | None]:
    key = os.environ.get("KAKAO_REST_API_KEY" if item["kind"] == "KAKAO" else "DATA_GO_KR_SERVICE_KEY", "")
    result = {
        "id": item["id"],
        "name": item["name"],
        "operation": item["operation"],
        **({"sample": sample_label} if sample_label else {}),
        "portal": item["portal"],
        **swagger_meta(item["id"]),
        "keyAvailable": bool(key),
        "httpStatus": None,
        "businessStatus": "KEY_MISSING",
    }
    if not key:
        return result, None

    headers: dict[str, str] = {}
    req_params = dict(params)
    if item["kind"] == "KAKAO":
        headers["Authorization"] = "KakaoAK " + key
    else:
        key_param = "ServiceKey" if item["id"] == "15077871" else "serviceKey"
        req_params[key_param] = unquote(key)

    req = urllib.request.Request(item["endpoint"] + "?" + urlencode(req_params), headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=20) as response:
            result["httpStatus"] = response.status
            raw = response.read(1_000_000)
        if item["kind"] == "KAKAO":
            observed = inspect_kakao(raw, item["operation"], item["required"])
            result.update(observed)
            return result, None
        observed, serv_id = inspect_xml(raw, item["id"], item["operation"], item["required"])
        result.update(observed)
        return result, serv_id
    except urllib.error.HTTPError as error:
        raw_err = b""
        try:
            raw_err = error.read(2_000)
        except Exception:
            pass
        result["httpStatus"] = error.code
        text_err = raw_err.decode("utf-8", "replace")
        if error.code == 403 and ("SERVICE_KEY_IS_NOT_REGISTERED_ERROR" in text_err or '"returnReasonCode": "30"' in text_err or "<returnReasonCode>30<" in text_err):
            result["businessStatus"] = "KEY_NOT_SUBSCRIBED"
            result["fields"] = {k: False for k in item["required"]}
            result["schemaNotes"] = {"portalReasonCode": "30", "action": "data.go.kr 1-click 활용신청 필요"}
        elif error.code in (401, 403):
            result["businessStatus"] = "AUTH_ERROR"
        else:
            result["businessStatus"] = "HTTP_ERROR"
    except (ET.ParseError, ValueError, TypeError):
        result["businessStatus"] = "PARSE_ERROR"
    except Exception as exc:
        result["businessStatus"] = "TRANSPORT_ERROR"
        result["schemaNotes"] = {"errorType": type(exc).__name__}
    return result, None


def main() -> None:
    load_dotenv_into_environ()
    ap = argparse.ArgumentParser()
    ap.add_argument("--output", type=Path)
    ap.add_argument("--month", default="202610")
    args = ap.parse_args()
    if len(args.month) != 6 or not args.month.isdigit() or not 1 <= int(args.month[4:]) <= 12:
        ap.error("month must be YYYYMM")

    results: list[dict] = []
    serv_ids: dict[str, str | None] = {}

    for item in OPERATIONS:
        ident = item["id"]
        op = item["operation"]
        if ident in ("15126473", "15126475", "15126472", "15126474"):
            row, _ = call_operation(item, {"LAWD_CD": "11110", "DEAL_YMD": args.month, "pageNo": 1, "numOfRows": 5}, sample_label="서울 종로구(11110)")
            results.append(row)
            if ident == "15126473":
                for gj_code, gj_name in [("12210", "전남광주 동구(12210)"), ("12300", "전남광주 북구(12300)"), ("12330", "전남광주 광산구(12330)")]:
                    gj_row, _ = call_operation(item, {"LAWD_CD": gj_code, "DEAL_YMD": args.month, "pageNo": 1, "numOfRows": 2}, sample_label=gj_name)
                    results.append(gj_row)
        elif ident == "15134735":
            building = ("11710", "10100", "0040", "0000", "서울 송파구 잠실동 40") if op == "getBrExposPubuseAreaInfo" else ("11680", "10500", "0159", "0000", "서울 강남구 삼성동 159")
            row, _ = call_operation(item, {"sigunguCd": building[0], "bjdongCd": building[1], "platGbCd": "0", "bun": building[2], "ji": building[3], "pageNo": 1, "numOfRows": 3}, sample_label=building[4])
            results.append(row)
        elif ident == "15108347" and op == "LcgvWelfarelist":
            row, sid = call_operation(item, {"pageNo": 1, "numOfRows": 5, "intrsThemaArray": "040"}, sample_label="주거(040)")
            serv_ids[ident] = sid
            results.append(row)
        elif ident == "15108347" and op == "LcgvWelfaredetailed":
            sid = serv_ids.get(ident)
            if sid:
                row, _ = call_operation(item, {"servId": sid}, sample_label=f"servId={sid}")
                results.append(row)
            else:
                results.append({"id": ident, "name": item["name"], "operation": op, "businessStatus": "BLOCKED_LIST_ID"})
        elif ident == "15090532" and op == "NationalWelfarelistV001":
            row, sid = call_operation(item, {"callTp": "L", "srchKeyCode": "003", "pageNo": 1, "numOfRows": 50, "intrsThemaArray": "040"}, sample_label="주거(040)")
            serv_ids[ident] = sid
            results.append(row)
        elif ident == "15090532" and op == "NationalWelfaredetailedV001":
            sid = serv_ids.get(ident)
            if sid:
                row, _ = call_operation(item, {"callTp": "D", "servId": sid}, sample_label=f"servId={sid}")
                results.append(row)
            else:
                results.append({"id": ident, "name": item["name"], "operation": op, "businessStatus": "BLOCKED_LIST_ID"})
        elif ident == "15108420":
            row, _ = call_operation(item, {"pageNo": 1, "numOfRows": 3}, sample_label="모집공고 표본")
            results.append(row)
        elif ident == "15077871":
            row, _ = call_operation(item, {"pageNo": 1, "numOfRows": 3, "type": "xml", "locatadd_nm": "서울특별시 종로구"}, sample_label="서울 종로구")
            results.append(row)
        elif ident == "kakao" and op == "address.json":
            r1, _ = call_operation(item, {"query": "서울특별시 강남구 테헤란로 212"}, sample_label="강남구 도로명 전체")
            r2, _ = call_operation(item, {"query": "광주 북구 용봉로 77"}, sample_label="전남광주 북구(개편코드 검증)")
            results.extend([r1, r2])
        elif ident == "kakao" and op == "keyword.json":
            r, _ = call_operation(item, {"query": "역삼역 오피스텔", "size": 2}, sample_label="키워드 검색")
            results.append(r)
        elif ident == "kakao" and op == "coord2regioncode.json":
            r, _ = call_operation(item, {"x": "127.0396", "y": "37.5013"}, sample_label="좌표→법정동")
            results.append(r)

    summary = {
        "totalProbes": len(results),
        "liveSuccess": sum(1 for r in results if r.get("businessStatus") == "SUCCESS"),
        "keyNotSubscribed": sum(1 for r in results if r.get("businessStatus") == "KEY_NOT_SUBSCRIBED"),
        "otherErrors": sum(1 for r in results if r.get("businessStatus") not in ("SUCCESS", "KEY_NOT_SUBSCRIBED")),
    }
    report = {
        "checkedAt": datetime.datetime.now(datetime.timezone.utc).isoformat(),
        "policy": "field-presence and structural notes only; no raw errors, keys, bodies or query URLs; Swagger A-grade + live probe results combined",
        "summary": summary,
        "results": results,
    }
    text = json.dumps(report, ensure_ascii=False, indent=2) + "\n"
    if args.output:
        args.output.write_text(text, encoding="utf-8")
    print(json.dumps({"summary": summary, "output": str(args.output) if args.output else None}, ensure_ascii=False))


if __name__ == "__main__":
    main()
