# 저장소 내부 PRD 렌더링 도구

`prd-all-in-one-builder`와 `report-builder`의 필요한 렌더러 파일을 Agent-toolkit의 canonical skill에서 복사해 둔 사본이다. 프로젝트의 `prd-deck.json`을 오프라인 `prd.html`로 재생성할 때 사용한다. 원본 스킬을 수정한 뒤에는 이 사본도 동기화하고 패키지 검사를 다시 실행한다. React 그래프 번들의 라이선스는 `report-builder/assets/react-graphs.LICENSE.txt`에 있다.

```bash
python3 docs/_scripts/prd-engine/prd-all-in-one-builder/scripts/render_prd_html.py \
  --package-dir docs/domains/housing/features/feat1-feat2-integration \
  --deck-json docs/domains/housing/features/feat1-feat2-integration/prd-deck.json \
  --react
```

검사: `python3 docs/_scripts/prd-engine/prd-all-in-one-builder/scripts/validate_feature_package.py docs/domains/housing/features/feat1-feat2-integration`
