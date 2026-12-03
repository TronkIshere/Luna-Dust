# Issue Dependency Graph

> Generated. Solid arrows: hard / decision / integration / gate dependencies (mirrored as native GitHub "blocked by" relationships). Dotted arrows: soft dependencies (recorded in issue bodies only). Nodes from other phases are shown with a `↗` prefix. An arrow `A --> B` means **A must be accepted before B**.

## Cross-phase gate chain

```mermaid
flowchart LR
    P0_GATE_01["#7 P0-GATE-01"] --> P1_PLN_01["#8 P1-PLN-01"]
    P0_GATE_01["#7 P0-GATE-01"] --> P1_REF_01["#9 P1-REF-01"]
    P0_GATE_01["#7 P0-GATE-01"] --> P4_QA_02["#73 P4-QA-02"]
    P0_GATE_01["#7 P0-GATE-01"] --> P6_DEC_21["#99 P6-DEC-21"]
    P0_GATE_01["#7 P0-GATE-01"] --> P6_DEC_32["#101 P6-DEC-32"]
    P0_GATE_01["#7 P0-GATE-01"] --> P7_DEC_05["#122 P7-DEC-05"]
    P0_GATE_01["#7 P0-GATE-01"] --> P8_DEC_39["#128 P8-DEC-39"]
    P1_ADR_03["#32 P1-ADR-03"] --> P2_GD_03["#42 P2-GD-03"]
    P1_ADR_03["#32 P1-ADR-03"] --> P2_GD_04["#43 P2-GD-04"]
    P1_ADR_03["#32 P1-ADR-03"] --> P2_RL_03["#48 P2-RL-03"]
    P1_ADR_05["#34 P1-ADR-05"] --> P2_RT_01["#51 P2-RT-01"]
    P1_ADR_10["#36 P1-ADR-10"] --> P9_ADR_10["#135 P9-ADR-10"]
    P1_GATE_01["#39 P1-GATE-01"] --> P2_DATA_01["#46 P2-DATA-01"]
    P1_GATE_01["#39 P1-GATE-01"] --> P2_GD_01["#40 P2-GD-01"]
    P1_GATE_01["#39 P1-GATE-01"] --> P2_RL_01["#45 P2-RL-01"]
    P1_GATE_01["#39 P1-GATE-01"] --> P5_ADR_06["#80 P5-ADR-06"]
    P1_GATE_01["#39 P1-GATE-01"] --> P5_ADR_08["#79 P5-ADR-08"]
    P1_GATE_01["#39 P1-GATE-01"] --> P5_ADR_11["#81 P5-ADR-11"]
    P1_GATE_G0["#38 P1-GATE-G0"] --> P2_ART_01["#44 P2-ART-01"]
    P2_ADR_12["#50 P2-ADR-12"] --> P6_LO_01["#111 P6-LO-01"]
    P2_GATE_01["#54 P2-GATE-01"] --> P3_GD_01["#58 P3-GD-01"]
    P2_GATE_01["#54 P2-GATE-01"] --> P3_GD_02["#62 P3-GD-02"]
    P2_GATE_01["#54 P2-GATE-01"] --> P3_GD_03["#65 P3-GD-03"]
    P2_GATE_01["#54 P2-GATE-01"] --> P3_GD_04["#67 P3-GD-04"]
    P2_GATE_01["#54 P2-GATE-01"] --> P3_QA_01["#68 P3-QA-01"]
    P2_GATE_01["#54 P2-GATE-01"] --> P3_RL_01["#55 P3-RL-01"]
    P2_GATE_01["#54 P2-GATE-01"] --> P3_RL_03["#57 P3-RL-03"]
    P2_GATE_01["#54 P2-GATE-01"] --> P3_RL_04["#60 P3-RL-04"]
    P2_GATE_01["#54 P2-GATE-01"] --> P3_RL_05["#61 P3-RL-05"]
    P2_GATE_01["#54 P2-GATE-01"] --> P3_RL_06["#64 P3-RL-06"]
    P2_GATE_01["#54 P2-GATE-01"] --> P3_RL_07["#66 P3-RL-07"]
    P2_GATE_01["#54 P2-GATE-01"] --> P5_GD_01["#92 P5-GD-01"]
    P3_GATE_01["#72 P3-GATE-01"] --> P4_QA_01["#74 P4-QA-01"]
    P3_GATE_01["#72 P3-GATE-01"] --> P5_BE_07["#90 P5-BE-07"]
    P3_GATE_01["#72 P3-GATE-01"] --> P5_DATA_01["#95 P5-DATA-01"]
    P4_GATE_01["#78 P4-GATE-01"] --> P5_BE_07["#90 P5-BE-07"]
    P4_GATE_01["#78 P4-GATE-01"] --> P5_DEC_40["#89 P5-DEC-40"]
    P4_GATE_01["#78 P4-GATE-01"] --> P6_DEC_01["#100 P6-DEC-01"]
    P4_GATE_01["#78 P4-GATE-01"] --> P6_GATE_ENTRY["#102 P6-GATE-ENTRY"]
    P5_ADR_04B["#96 P5-ADR-04B"] --> P6_DATA_01["#104 P6-DATA-01"]
    P5_GATE_01["#98 P5-GATE-01"] --> P6_GATE_ENTRY["#102 P6-GATE-ENTRY"]
    P5_GATE_01["#98 P5-GATE-01"] --> P7_OPS_01["#121 P7-OPS-01"]
    P5_GATE_01["#98 P5-GATE-01"] --> P9_ADR_10["#135 P9-ADR-10"]
    P5_GATE_01["#98 P5-GATE-01"] --> P9_SOL_04["#139 P9-SOL-04"]
    P6_GATE_01["#116 P6-GATE-01"] --> P7_OPS_02["#123 P7-OPS-02"]
    P6_GATE_01["#116 P6-GATE-01"] --> P7_QA_01["#117 P7-QA-01"]
    P6_GATE_01["#116 P6-GATE-01"] --> P7_QA_02["#118 P7-QA-02"]
    P6_GATE_01["#116 P6-GATE-01"] --> P7_QA_03["#119 P7-QA-03"]
    P6_GATE_01["#116 P6-GATE-01"] --> P7_QA_04["#120 P7-QA-04"]
    P7_GATE_G2["#126 P7-GATE-G2"] --> P8_DEC_38["#131 P8-DEC-38"]
    P7_GATE_G2["#126 P7-GATE-G2"] --> P8_LO_01["#129 P8-LO-01"]
    P7_GATE_G2["#126 P7-GATE-G2"] --> P8_NAR_01["#133 P8-NAR-01"]
    P7_GATE_G2["#126 P7-GATE-G2"] --> P8_OPS_01["#127 P8-OPS-01"]
```

## P0 — Alignment and Environment

```mermaid
flowchart TD
    P0_DEC_01["#1 P0-DEC-01"]
    P0_DOC_01["#2 P0-DOC-01"]
    P0_ENV_01["#3 P0-ENV-01"]
    P0_ENV_02["#4 P0-ENV-02"]
    P0_ENV_03["#5 P0-ENV-03"]
    P0_PLN_01["#6 P0-PLN-01"]
    P0_GATE_01["#7 P0-GATE-01"]
    P0_DEC_01["#1 P0-DEC-01"] -.-> P0_ENV_02
    P0_ENV_01["#3 P0-ENV-01"] --> P0_ENV_03
    P0_DEC_01["#1 P0-DEC-01"] --> P0_PLN_01
    P0_DEC_01["#1 P0-DEC-01"] --> P0_GATE_01
    P0_DOC_01["#2 P0-DOC-01"] --> P0_GATE_01
    P0_ENV_01["#3 P0-ENV-01"] --> P0_GATE_01
    P0_ENV_02["#4 P0-ENV-02"] --> P0_GATE_01
    P0_ENV_03["#5 P0-ENV-03"] --> P0_GATE_01
    P0_PLN_01["#6 P0-PLN-01"] --> P0_GATE_01
```

## P1 — Research and Technical Spikes

```mermaid
flowchart TD
    P1_PLN_01["#8 P1-PLN-01"]
    P1_REF_01["#9 P1-REF-01"]
    P1_GD_R1["#10 P1-GD-R1"]
    P1_GD_R2["#11 P1-GD-R2"]
    P1_GD_R3["#12 P1-GD-R3"]
    P1_BE_R4["#13 P1-BE-R4"]
    P1_SOL_R5["#14 P1-SOL-R5"]
    P1_NAR_R6["#15 P1-NAR-R6"]
    P1_GD_E01["#16 P1-GD-E01"]
    P1_GD_E02["#17 P1-GD-E02"]
    P1_GD_E03["#18 P1-GD-E03"]
    P1_GD_E04["#19 P1-GD-E04"]
    P1_GD_E05["#20 P1-GD-E05"]
    P1_ART_E06["#21 P1-ART-E06"]
    P1_RB_E07["#22 P1-RB-E07"]
    P1_RB_E08["#23 P1-RB-E08"]
    P1_RB_E09["#24 P1-RB-E09"]
    P1_BE_E10["#25 P1-BE-E10"]
    P1_BE_E11["#26 P1-BE-E11"]
    P1_SOL_E12["#27 P1-SOL-E12"]
    P1_SOL_E13["#28 P1-SOL-E13"]
    P1_SOL_E14["#29 P1-SOL-E14"]
    P1_ADR_01["#30 P1-ADR-01"]
    P1_ADR_02["#31 P1-ADR-02"]
    P1_ADR_03["#32 P1-ADR-03"]
    P1_ADR_04["#33 P1-ADR-04"]
    P1_ADR_05["#34 P1-ADR-05"]
    P1_ADR_07["#35 P1-ADR-07"]
    P1_ADR_10["#36 P1-ADR-10"]
    P1_INT_01["#37 P1-INT-01"]
    P1_GATE_G0["#38 P1-GATE-G0"]
    P1_GATE_01["#39 P1-GATE-01"]
    P0_GATE_01["↗ #7 P0-GATE-01"] --> P1_PLN_01
    P0_GATE_01["↗ #7 P0-GATE-01"] --> P1_REF_01
    P1_REF_01["#9 P1-REF-01"] --> P1_GD_R1
    P1_REF_01["#9 P1-REF-01"] --> P1_GD_R2
    P1_REF_01["#9 P1-REF-01"] --> P1_GD_R3
    P1_REF_01["#9 P1-REF-01"] --> P1_BE_R4
    P1_REF_01["#9 P1-REF-01"] --> P1_SOL_R5
    P1_REF_01["#9 P1-REF-01"] --> P1_NAR_R6
    P1_PLN_01["#8 P1-PLN-01"] --> P1_GD_E01
    P1_GD_R1["#10 P1-GD-R1"] -.-> P1_GD_E01
    P1_PLN_01["#8 P1-PLN-01"] --> P1_GD_E02
    P1_GD_R2["#11 P1-GD-R2"] -.-> P1_GD_E02
    P1_PLN_01["#8 P1-PLN-01"] --> P1_GD_E03
    P1_GD_R3["#12 P1-GD-R3"] -.-> P1_GD_E03
    P1_PLN_01["#8 P1-PLN-01"] --> P1_GD_E04
    P1_GD_E03["#18 P1-GD-E03"] -.-> P1_GD_E04
    P1_GD_R3["#12 P1-GD-R3"] -.-> P1_GD_E04
    P1_PLN_01["#8 P1-PLN-01"] --> P1_GD_E05
    P1_GD_R2["#11 P1-GD-R2"] -.-> P1_GD_E05
    P1_PLN_01["#8 P1-PLN-01"] --> P1_ART_E06
    P1_PLN_01["#8 P1-PLN-01"] --> P1_RB_E07
    P1_GD_E03["#18 P1-GD-E03"] -.-> P1_RB_E07
    P1_GD_E02["#17 P1-GD-E02"] -.-> P1_RB_E07
    P1_BE_R4["#13 P1-BE-R4"] -.-> P1_RB_E07
    P1_PLN_01["#8 P1-PLN-01"] --> P1_RB_E08
    P1_RB_E07["#22 P1-RB-E07"] -.-> P1_RB_E08
    P1_PLN_01["#8 P1-PLN-01"] --> P1_RB_E09
    P1_PLN_01["#8 P1-PLN-01"] --> P1_BE_E10
    P1_BE_R4["#13 P1-BE-R4"] -.-> P1_BE_E10
    P1_PLN_01["#8 P1-PLN-01"] --> P1_BE_E11
    P1_BE_R4["#13 P1-BE-R4"] -.-> P1_BE_E11
    P1_PLN_01["#8 P1-PLN-01"] --> P1_SOL_E12
    P1_SOL_R5["#14 P1-SOL-R5"] -.-> P1_SOL_E12
    P1_PLN_01["#8 P1-PLN-01"] --> P1_SOL_E13
    P1_SOL_R5["#14 P1-SOL-R5"] -.-> P1_SOL_E13
    P1_PLN_01["#8 P1-PLN-01"] --> P1_SOL_E14
    P1_SOL_R5["#14 P1-SOL-R5"] -.-> P1_SOL_E14
    P1_RB_E07["#22 P1-RB-E07"] --> P1_ADR_01
    P1_RB_E08["#23 P1-RB-E08"] --> P1_ADR_01
    P1_GD_E02["#17 P1-GD-E02"] --> P1_ADR_01
    P1_GD_E03["#18 P1-GD-E03"] --> P1_ADR_01
    P1_GD_R1["#10 P1-GD-R1"] --> P1_ADR_01
    P1_GD_R2["#11 P1-GD-R2"] --> P1_ADR_01
    P1_GD_R3["#12 P1-GD-R3"] --> P1_ADR_01
    P1_BE_R4["#13 P1-BE-R4"] --> P1_ADR_01
    P1_ADR_01["#30 P1-ADR-01"] --> P1_ADR_02
    P1_GD_E01["#16 P1-GD-E01"] --> P1_ADR_02
    P1_GD_E03["#18 P1-GD-E03"] --> P1_ADR_02
    P1_GD_E04["#19 P1-GD-E04"] --> P1_ADR_02
    P1_ADR_01["#30 P1-ADR-01"] --> P1_ADR_03
    P1_GD_E04["#19 P1-GD-E04"] --> P1_ADR_03
    P1_GD_E05["#20 P1-GD-E05"] --> P1_ADR_03
    P1_RB_E09["#24 P1-RB-E09"] --> P1_ADR_03
    P1_ADR_01["#30 P1-ADR-01"] --> P1_ADR_04
    P1_GD_E02["#17 P1-GD-E02"] --> P1_ADR_04
    P1_ADR_01["#30 P1-ADR-01"] --> P1_ADR_05
    P1_RB_E07["#22 P1-RB-E07"] --> P1_ADR_05
    P1_BE_E11["#26 P1-BE-E11"] --> P1_ADR_05
    P1_RB_E08["#23 P1-RB-E08"] --> P1_ADR_07
    P1_SOL_R5["#14 P1-SOL-R5"] --> P1_ADR_10
    P1_SOL_E12["#27 P1-SOL-E12"] --> P1_ADR_10
    P1_SOL_E13["#28 P1-SOL-E13"] --> P1_ADR_10
    P1_SOL_E14["#29 P1-SOL-E14"] --> P1_ADR_10
    P1_ADR_01["#30 P1-ADR-01"] --> P1_INT_01
    P1_ADR_02["#31 P1-ADR-02"] --> P1_INT_01
    P1_ADR_03["#32 P1-ADR-03"] --> P1_INT_01
    P1_ADR_04["#33 P1-ADR-04"] --> P1_INT_01
    P1_ADR_05["#34 P1-ADR-05"] --> P1_INT_01
    P1_ADR_07["#35 P1-ADR-07"] --> P1_INT_01
    P1_ADR_10["#36 P1-ADR-10"] --> P1_INT_01
    P1_BE_E10["#25 P1-BE-E10"] --> P1_INT_01
    P1_NAR_R6["#15 P1-NAR-R6"] --> P1_INT_01
    P1_ART_E06["#21 P1-ART-E06"] --> P1_GATE_G0
    P1_GD_E04["#19 P1-GD-E04"] --> P1_GATE_G0
    P1_RB_E08["#23 P1-RB-E08"] --> P1_GATE_G0
    P1_INT_01["#37 P1-INT-01"] --> P1_GATE_01
    P1_GATE_G0["#38 P1-GATE-G0"] --> P1_GATE_01
    P1_GD_R1["#10 P1-GD-R1"] --> P1_GATE_01
    P1_GD_R2["#11 P1-GD-R2"] --> P1_GATE_01
    P1_GD_R3["#12 P1-GD-R3"] --> P1_GATE_01
    P1_BE_R4["#13 P1-BE-R4"] --> P1_GATE_01
    P1_SOL_R5["#14 P1-SOL-R5"] --> P1_GATE_01
    P1_BE_E11["#26 P1-BE-E11"] --> P1_GATE_01
```

## P2 — Core Foundations and First Vertical Slice

```mermaid
flowchart TD
    P2_GD_01["#40 P2-GD-01"]
    P2_GD_02["#41 P2-GD-02"]
    P2_GD_03["#42 P2-GD-03"]
    P2_GD_04["#43 P2-GD-04"]
    P2_ART_01["#44 P2-ART-01"]
    P2_RL_01["#45 P2-RL-01"]
    P2_RL_02["#47 P2-RL-02"]
    P2_DATA_01["#46 P2-DATA-01"]
    P2_RL_03["#48 P2-RL-03"]
    P2_RL_04["#49 P2-RL-04"]
    P2_ADR_12["#50 P2-ADR-12"]
    P2_RT_01["#51 P2-RT-01"]
    P2_INT_01["#52 P2-INT-01"]
    P2_QA_01["#53 P2-QA-01"]
    P2_GATE_01["#54 P2-GATE-01"]
    P1_GATE_01["↗ #39 P1-GATE-01"] --> P2_GD_01
    P2_GD_01["#40 P2-GD-01"] --> P2_GD_02
    P2_ART_01["#44 P2-ART-01"] -.-> P2_GD_02
    P2_GD_01["#40 P2-GD-01"] --> P2_GD_03
    P1_ADR_03["↗ #32 P1-ADR-03"] --> P2_GD_03
    P2_GD_01["#40 P2-GD-01"] --> P2_GD_04
    P1_ADR_03["↗ #32 P1-ADR-03"] --> P2_GD_04
    P1_GATE_G0["↗ #38 P1-GATE-G0"] --> P2_ART_01
    P1_GATE_01["↗ #39 P1-GATE-01"] --> P2_RL_01
    P2_RL_01["#45 P2-RL-01"] --> P2_RL_02
    P2_DATA_01["#46 P2-DATA-01"] --> P2_RL_02
    P1_GATE_01["↗ #39 P1-GATE-01"] --> P2_DATA_01
    P2_RL_01["#45 P2-RL-01"] --> P2_RL_03
    P2_GD_01["#40 P2-GD-01"] --> P2_RL_03
    P1_ADR_03["↗ #32 P1-ADR-03"] --> P2_RL_03
    P2_RL_02["#47 P2-RL-02"] -.-> P2_RL_03
    P2_RL_01["#45 P2-RL-01"] --> P2_RL_04
    P2_DATA_01["#46 P2-DATA-01"] --> P2_RL_04
    P2_RL_04["#49 P2-RL-04"] --> P2_ADR_12
    P1_ADR_05["↗ #34 P1-ADR-05"] --> P2_RT_01
    P2_GD_01["#40 P2-GD-01"] --> P2_RT_01
    P2_RL_01["#45 P2-RL-01"] --> P2_RT_01
    P2_GD_02["#41 P2-GD-02"] --> P2_INT_01
    P2_GD_03["#42 P2-GD-03"] --> P2_INT_01
    P2_GD_04["#43 P2-GD-04"] --> P2_INT_01
    P2_RL_02["#47 P2-RL-02"] --> P2_INT_01
    P2_RL_03["#48 P2-RL-03"] --> P2_INT_01
    P2_DATA_01["#46 P2-DATA-01"] --> P2_INT_01
    P2_RT_01["#51 P2-RT-01"] --> P2_INT_01
    P2_ART_01["#44 P2-ART-01"] --> P2_INT_01
    P2_INT_01["#52 P2-INT-01"] --> P2_QA_01
    P2_ADR_12["#50 P2-ADR-12"] --> P2_QA_01
    P2_QA_01["#53 P2-QA-01"] --> P2_GATE_01
```

## P3 — Core Gameplay Systems

```mermaid
flowchart TD
    P3_RL_01["#55 P3-RL-01"]
    P3_RL_02["#56 P3-RL-02"]
    P3_RL_03["#57 P3-RL-03"]
    P3_GD_01["#58 P3-GD-01"]
    P3_INT_01["#59 P3-INT-01"]
    P3_RL_04["#60 P3-RL-04"]
    P3_RL_05["#61 P3-RL-05"]
    P3_GD_02["#62 P3-GD-02"]
    P3_INT_02["#63 P3-INT-02"]
    P3_RL_06["#64 P3-RL-06"]
    P3_GD_03["#65 P3-GD-03"]
    P3_RL_07["#66 P3-RL-07"]
    P3_GD_04["#67 P3-GD-04"]
    P3_QA_01["#68 P3-QA-01"]
    P3_QA_02["#69 P3-QA-02"]
    P3_INT_03["#70 P3-INT-03"]
    P3_QA_03["#71 P3-QA-03"]
    P3_GATE_01["#72 P3-GATE-01"]
    P2_GATE_01["↗ #54 P2-GATE-01"] --> P3_RL_01
    P3_RL_01["#55 P3-RL-01"] --> P3_RL_02
    P2_GATE_01["↗ #54 P2-GATE-01"] --> P3_RL_03
    P3_RL_01["#55 P3-RL-01"] -.-> P3_RL_03
    P2_GATE_01["↗ #54 P2-GATE-01"] --> P3_GD_01
    P3_RL_01["#55 P3-RL-01"] --> P3_INT_01
    P3_RL_02["#56 P3-RL-02"] --> P3_INT_01
    P3_RL_03["#57 P3-RL-03"] --> P3_INT_01
    P3_GD_01["#58 P3-GD-01"] --> P3_INT_01
    P2_GATE_01["↗ #54 P2-GATE-01"] --> P3_RL_04
    P2_GATE_01["↗ #54 P2-GATE-01"] --> P3_RL_05
    P2_GATE_01["↗ #54 P2-GATE-01"] --> P3_GD_02
    P3_RL_04["#60 P3-RL-04"] --> P3_INT_02
    P3_RL_05["#61 P3-RL-05"] --> P3_INT_02
    P3_GD_02["#62 P3-GD-02"] --> P3_INT_02
    P3_INT_01["#59 P3-INT-01"] --> P3_INT_02
    P2_GATE_01["↗ #54 P2-GATE-01"] --> P3_RL_06
    P3_RL_01["#55 P3-RL-01"] -.-> P3_RL_06
    P3_RL_04["#60 P3-RL-04"] -.-> P3_RL_06
    P2_GATE_01["↗ #54 P2-GATE-01"] --> P3_GD_03
    P3_RL_06["#64 P3-RL-06"] -.-> P3_GD_03
    P2_GATE_01["↗ #54 P2-GATE-01"] --> P3_RL_07
    P3_RL_01["#55 P3-RL-01"] -.-> P3_RL_07
    P3_RL_04["#60 P3-RL-04"] -.-> P3_RL_07
    P2_GATE_01["↗ #54 P2-GATE-01"] --> P3_GD_04
    P2_GATE_01["↗ #54 P2-GATE-01"] --> P3_QA_01
    P3_RL_01["#55 P3-RL-01"] --> P3_QA_02
    P3_RL_04["#60 P3-RL-04"] --> P3_QA_02
    P3_RL_05["#61 P3-RL-05"] --> P3_QA_02
    P3_RL_02["#56 P3-RL-02"] -.-> P3_QA_02
    P3_RL_03["#57 P3-RL-03"] -.-> P3_QA_02
    P3_RL_06["#64 P3-RL-06"] -.-> P3_QA_02
    P3_RL_07["#66 P3-RL-07"] -.-> P3_QA_02
    P3_INT_01["#59 P3-INT-01"] --> P3_INT_03
    P3_INT_02["#63 P3-INT-02"] --> P3_INT_03
    P3_RL_06["#64 P3-RL-06"] --> P3_INT_03
    P3_GD_03["#65 P3-GD-03"] --> P3_INT_03
    P3_RL_07["#66 P3-RL-07"] --> P3_INT_03
    P3_GD_04["#67 P3-GD-04"] --> P3_INT_03
    P3_QA_01["#68 P3-QA-01"] --> P3_INT_03
    P3_INT_03["#70 P3-INT-03"] --> P3_QA_03
    P3_QA_02["#69 P3-QA-02"] --> P3_QA_03
    P3_QA_03["#71 P3-QA-03"] --> P3_GATE_01
```

## P4 — Prototype Integration and Fun Validation

```mermaid
flowchart TD
    P4_QA_02["#73 P4-QA-02"]
    P4_QA_01["#74 P4-QA-01"]
    P4_QA_03["#75 P4-QA-03"]
    P4_QA_04["#76 P4-QA-04"]
    P4_DEC_01["#77 P4-DEC-01"]
    P4_GATE_01["#78 P4-GATE-01"]
    P0_GATE_01["↗ #7 P0-GATE-01"] --> P4_QA_02
    P3_GATE_01["↗ #72 P3-GATE-01"] -.-> P4_QA_02
    P3_GATE_01["↗ #72 P3-GATE-01"] --> P4_QA_01
    P4_QA_01["#74 P4-QA-01"] --> P4_QA_03
    P4_QA_02["#73 P4-QA-02"] --> P4_QA_03
    P4_QA_03["#75 P4-QA-03"] --> P4_QA_04
    P4_QA_04["#76 P4-QA-04"] --> P4_DEC_01
    P4_DEC_01["#77 P4-DEC-01"] --> P4_GATE_01
```

## P5 — Online Backend Foundation

```mermaid
flowchart TD
    P5_ADR_08["#79 P5-ADR-08"]
    P5_ADR_06["#80 P5-ADR-06"]
    P5_ADR_11["#81 P5-ADR-11"]
    P5_BE_01["#82 P5-BE-01"]
    P5_BE_02["#83 P5-BE-02"]
    P5_BE_03["#84 P5-BE-03"]
    P5_BE_04["#85 P5-BE-04"]
    P5_BE_05["#86 P5-BE-05"]
    P5_BE_06["#87 P5-BE-06"]
    P5_INT_01["#88 P5-INT-01"]
    P5_DEC_40["#89 P5-DEC-40"]
    P5_BE_07["#90 P5-BE-07"]
    P5_BE_08["#91 P5-BE-08"]
    P5_GD_01["#92 P5-GD-01"]
    P5_INT_02["#93 P5-INT-02"]
    P5_QA_01["#94 P5-QA-01"]
    P5_DATA_01["#95 P5-DATA-01"]
    P5_ADR_04B["#96 P5-ADR-04B"]
    P5_INT_03["#97 P5-INT-03"]
    P5_GATE_01["#98 P5-GATE-01"]
    P1_GATE_01["↗ #39 P1-GATE-01"] --> P5_ADR_08
    P1_GATE_01["↗ #39 P1-GATE-01"] --> P5_ADR_06
    P1_GATE_01["↗ #39 P1-GATE-01"] --> P5_ADR_11
    P5_ADR_08["#79 P5-ADR-08"] --> P5_BE_01
    P5_ADR_06["#80 P5-ADR-06"] --> P5_BE_02
    P5_BE_01["#82 P5-BE-01"] --> P5_BE_02
    P5_ADR_11["#81 P5-ADR-11"] --> P5_BE_03
    P5_BE_02["#83 P5-BE-02"] --> P5_BE_03
    P5_BE_02["#83 P5-BE-02"] --> P5_BE_04
    P5_BE_02["#83 P5-BE-02"] --> P5_BE_05
    P5_BE_04["#85 P5-BE-04"] --> P5_BE_05
    P5_BE_02["#83 P5-BE-02"] --> P5_BE_06
    P5_BE_03["#84 P5-BE-03"] --> P5_BE_06
    P5_BE_03["#84 P5-BE-03"] --> P5_INT_01
    P5_BE_04["#85 P5-BE-04"] --> P5_INT_01
    P5_BE_05["#86 P5-BE-05"] --> P5_INT_01
    P5_BE_06["#87 P5-BE-06"] --> P5_INT_01
    P4_GATE_01["↗ #78 P4-GATE-01"] --> P5_DEC_40
    P4_GATE_01["↗ #78 P4-GATE-01"] --> P5_BE_07
    P5_INT_01["#88 P5-INT-01"] --> P5_BE_07
    P5_DEC_40["#89 P5-DEC-40"] --> P5_BE_07
    P3_GATE_01["↗ #72 P3-GATE-01"] --> P5_BE_07
    P5_BE_07["#90 P5-BE-07"] --> P5_BE_08
    P5_BE_05["#86 P5-BE-05"] --> P5_BE_08
    P5_BE_03["#84 P5-BE-03"] --> P5_GD_01
    P2_GATE_01["↗ #54 P2-GATE-01"] --> P5_GD_01
    P5_BE_07["#90 P5-BE-07"] -.-> P5_GD_01
    P5_BE_07["#90 P5-BE-07"] --> P5_INT_02
    P5_BE_08["#91 P5-BE-08"] --> P5_INT_02
    P5_GD_01["#92 P5-GD-01"] --> P5_INT_02
    P5_INT_02["#93 P5-INT-02"] --> P5_QA_01
    P5_BE_02["#83 P5-BE-02"] --> P5_DATA_01
    P3_GATE_01["↗ #72 P3-GATE-01"] --> P5_DATA_01
    P5_DATA_01["#95 P5-DATA-01"] --> P5_ADR_04B
    P5_ADR_04B["#96 P5-ADR-04B"] --> P5_INT_03
    P5_INT_02["#93 P5-INT-02"] --> P5_INT_03
    P5_QA_01["#94 P5-QA-01"] --> P5_GATE_01
    P5_INT_03["#97 P5-INT-03"] --> P5_GATE_01
```

## P6 — Canto I Production

```mermaid
flowchart TD
    P6_DEC_01["#100 P6-DEC-01"]
    P6_DEC_32["#101 P6-DEC-32"]
    P6_GATE_ENTRY["#102 P6-GATE-ENTRY"]
    P6_NAR_01["#103 P6-NAR-01"]
    P6_DATA_01["#104 P6-DATA-01"]
    P6_RL_01["#105 P6-RL-01"]
    P6_LD_01["#106 P6-LD-01"]
    P6_ART_01["#107 P6-ART-01"]
    P6_AUD_01["#108 P6-AUD-01"]
    P6_NAR_02["#109 P6-NAR-02"]
    P6_GD_01["#110 P6-GD-01"]
    P6_LO_01["#111 P6-LO-01"]
    P6_QA_01["#112 P6-QA-01"]
    P6_INT_01["#113 P6-INT-01"]
    P6_INT_02["#114 P6-INT-02"]
    P6_QA_02["#115 P6-QA-02"]
    P6_GATE_01["#116 P6-GATE-01"]
    P6_DEC_38["#285 P6-DEC-38"]
    P6_DEC_43["#286 P6-DEC-43"]
    P6_LOC_01["#287 P6-LOC-01"]
    P6_RL_02["#288 P6-RL-02"]
    P6_RL_03["#289 P6-RL-03"]
    P6_RL_04["#290 P6-RL-04"]
    P6_LD_02["#291 P6-LD-02"]
    P6_ART_00["#292 P6-ART-00"]
    P6_ART_02["#293 P6-ART-02"]
    P6_ART_03["#294 P6-ART-03"]
    P6_ART_04["#295 P6-ART-04"]
    P6_ART_05["#296 P6-ART-05"]
    P6_ART_06["#297 P6-ART-06"]
    P6_ART_07["#298 P6-ART-07"]
    P6_GD_02["#299 P6-GD-02"]
    P6_GD_03["#300 P6-GD-03"]
    P6_AUD_00["#301 P6-AUD-00"]
    P6_BE_01["#307 P6-BE-01"]
    P6_BE_02["#308 P6-BE-02"]
    P6_BE_03["#309 P6-BE-03"]
    P6_BE_04["#310 P6-BE-04"]
    P4_GATE_01["↗ #78 P4-GATE-01"] --> P6_DEC_01
    P0_GATE_01["↗ #7 P0-GATE-01"] --> P6_DEC_32
    P4_GATE_01["↗ #78 P4-GATE-01"] --> P6_GATE_ENTRY
    P5_GATE_01["↗ #98 P5-GATE-01"] --> P6_GATE_ENTRY
    P6_DEC_01["#100 P6-DEC-01"] --> P6_GATE_ENTRY
    P6_DEC_32["#101 P6-DEC-32"] --> P6_GATE_ENTRY
    P6_DEC_38["#285 P6-DEC-38"] --> P6_GATE_ENTRY
    P6_DEC_43["#286 P6-DEC-43"] --> P6_GATE_ENTRY
    P6_DEC_01["#100 P6-DEC-01"] --> P6_NAR_01
    P6_DEC_32["#101 P6-DEC-32"] --> P6_NAR_01
    P6_DEC_38["#285 P6-DEC-38"] --> P6_NAR_01
    P6_GATE_ENTRY["#102 P6-GATE-ENTRY"] --> P6_DATA_01
    P5_ADR_04B["↗ #96 P5-ADR-04B"] --> P6_DATA_01
    P6_DATA_01["#104 P6-DATA-01"] --> P6_RL_01
    P6_DEC_38["#285 P6-DEC-38"] --> P6_RL_01
    P6_DATA_01["#104 P6-DATA-01"] --> P6_LD_01
    P6_NAR_01["#103 P6-NAR-01"] --> P6_LD_01
    P6_ART_00["#292 P6-ART-00"] --> P6_ART_01
    P6_AUD_00["#301 P6-AUD-00"] --> P6_AUD_01
    P6_NAR_01["#103 P6-NAR-01"] --> P6_NAR_02
    P6_DATA_01["#104 P6-DATA-01"] --> P6_NAR_02
    P6_LOC_01["#287 P6-LOC-01"] --> P6_NAR_02
    P6_GATE_ENTRY["#102 P6-GATE-ENTRY"] --> P6_GD_01
    P6_LD_01["#106 P6-LD-01"] --> P6_GD_01
    P6_RL_01["#105 P6-RL-01"] --> P6_GD_01
    P6_GATE_ENTRY["#102 P6-GATE-ENTRY"] --> P6_LO_01
    P2_ADR_12["↗ #50 P2-ADR-12"] --> P6_LO_01
    P6_GATE_ENTRY["#102 P6-GATE-ENTRY"] --> P6_QA_01
    P6_RL_01["#105 P6-RL-01"] --> P6_INT_01
    P6_LD_01["#106 P6-LD-01"] --> P6_INT_01
    P6_NAR_02["#109 P6-NAR-02"] --> P6_INT_01
    P6_ART_01["#107 P6-ART-01"] --> P6_INT_01
    P6_AUD_01["#108 P6-AUD-01"] --> P6_INT_01
    P6_GD_01["#110 P6-GD-01"] --> P6_INT_01
    P6_RL_02["#288 P6-RL-02"] --> P6_INT_01
    P6_RL_03["#289 P6-RL-03"] --> P6_INT_01
    P6_RL_04["#290 P6-RL-04"] --> P6_INT_01
    P6_LD_02["#291 P6-LD-02"] --> P6_INT_01
    P6_LOC_01["#287 P6-LOC-01"] --> P6_INT_01
    P6_ART_02["#293 P6-ART-02"] --> P6_INT_01
    P6_ART_03["#294 P6-ART-03"] --> P6_INT_01
    P6_ART_04["#295 P6-ART-04"] --> P6_INT_01
    P6_ART_05["#296 P6-ART-05"] --> P6_INT_01
    P6_ART_06["#297 P6-ART-06"] --> P6_INT_01
    P6_ART_07["#298 P6-ART-07"] --> P6_INT_01
    P6_GD_02["#299 P6-GD-02"] --> P6_INT_01
    P6_GD_03["#300 P6-GD-03"] --> P6_INT_01
    P6_BE_01["#307 P6-BE-01"] --> P6_INT_01
    P6_BE_02["#308 P6-BE-02"] --> P6_INT_01
    P6_BE_03["#309 P6-BE-03"] --> P6_INT_01
    P6_BE_04["#310 P6-BE-04"] --> P6_INT_01
    P6_INT_01["#113 P6-INT-01"] --> P6_INT_02
    P6_LO_01["#111 P6-LO-01"] --> P6_INT_02
    P6_INT_02["#114 P6-INT-02"] --> P6_QA_02
    P6_QA_01["#112 P6-QA-01"] --> P6_QA_02
    P6_QA_02["#115 P6-QA-02"] --> P6_GATE_01
    P6_GATE_ENTRY["#102 P6-GATE-ENTRY"] --> P6_LOC_01
    P6_DEC_38["#285 P6-DEC-38"] --> P6_LOC_01
    P6_DEC_43["#286 P6-DEC-43"] --> P6_LOC_01
    P6_DATA_01["#104 P6-DATA-01"] --> P6_RL_02
    P6_NAR_01["#103 P6-NAR-01"] --> P6_RL_02
    P6_DATA_01["#104 P6-DATA-01"] --> P6_RL_03
    P6_NAR_01["#103 P6-NAR-01"] --> P6_RL_03
    P6_DEC_38["#285 P6-DEC-38"] --> P6_RL_03
    P6_GATE_ENTRY["#102 P6-GATE-ENTRY"] --> P6_RL_04
    P6_DEC_38["#285 P6-DEC-38"] --> P6_RL_04
    P6_BE_03["#309 P6-BE-03"] --> P6_RL_04
    P6_DATA_01["#104 P6-DATA-01"] --> P6_LD_02
    P6_NAR_01["#103 P6-NAR-01"] --> P6_LD_02
    P6_RL_02["#288 P6-RL-02"] --> P6_LD_02
    P6_DEC_01["#100 P6-DEC-01"] --> P6_ART_00
    P6_DEC_38["#285 P6-DEC-38"] --> P6_ART_00
    P6_DEC_43["#286 P6-DEC-43"] --> P6_ART_00
    P6_ART_00["#292 P6-ART-00"] --> P6_ART_02
    P6_NAR_01["#103 P6-NAR-01"] --> P6_ART_02
    P6_ART_02["#293 P6-ART-02"] --> P6_ART_03
    P6_RL_01["#105 P6-RL-01"] --> P6_ART_03
    P6_ART_00["#292 P6-ART-00"] --> P6_ART_04
    P6_RL_02["#288 P6-RL-02"] --> P6_ART_04
    P6_ART_02["#293 P6-ART-02"] --> P6_ART_05
    P6_ART_00["#292 P6-ART-00"] --> P6_ART_06
    P6_RL_03["#289 P6-RL-03"] --> P6_ART_06
    P6_ART_00["#292 P6-ART-00"] --> P6_ART_07
    P6_GATE_ENTRY["#102 P6-GATE-ENTRY"] --> P6_GD_02
    P6_ART_07["#298 P6-ART-07"] --> P6_GD_02
    P6_LOC_01["#287 P6-LOC-01"] --> P6_GD_02
    P6_GATE_ENTRY["#102 P6-GATE-ENTRY"] --> P6_GD_03
    P6_DEC_43["#286 P6-DEC-43"] --> P6_GD_03
    P6_RL_03["#289 P6-RL-03"] --> P6_GD_03
    P6_DEC_01["#100 P6-DEC-01"] --> P6_AUD_00
    P6_GATE_ENTRY["#102 P6-GATE-ENTRY"] --> P6_BE_01
    P6_BE_01["#307 P6-BE-01"] --> P6_BE_02
    P6_RL_03["#289 P6-RL-03"] --> P6_BE_02
    P6_BE_01["#307 P6-BE-01"] --> P6_BE_03
    P6_BE_03["#309 P6-BE-03"] --> P6_BE_04
```

## P6.5 — Refactor Assets

```mermaid
flowchart TD
    X_P6_ART_03["↗ #294 P6-ART-03"] --> P65_ART_01["#326 P65-ART-01"]
    X_P6_ART_04["↗ #295 P6-ART-04"] --> P65_ART_01["#326 P65-ART-01"]
    X_P6_ART_06["↗ #297 P6-ART-06"] --> P65_ART_01["#326 P65-ART-01"]
    P65_ART_01["#326 P65-ART-01"] --> P65_ART_02["#327 P65-ART-02"]
    P65_ART_01["#326 P65-ART-01"] --> P65_GD_01["#328 P65-GD-01"]
    P65_ART_02["#327 P65-ART-02"] --> P65_GD_01["#328 P65-GD-01"]
    P65_ART_01["#326 P65-ART-01"] --> P65_ART_03["#329 P65-ART-03"]
    P65_ART_02["#327 P65-ART-02"] --> P65_ART_03["#329 P65-ART-03"]
    P65_GD_01["#328 P65-GD-01"] --> P65_ART_03["#329 P65-ART-03"]
    P65_ART_01["#326 P65-ART-01"] --> P65_ART_04["#330 P65-ART-04"]
    P65_ART_02["#327 P65-ART-02"] --> P65_ART_04["#330 P65-ART-04"]
    P65_GD_01["#328 P65-GD-01"] --> P65_ART_04["#330 P65-ART-04"]
    P65_ART_01["#326 P65-ART-01"] --> P65_ART_05["#331 P65-ART-05"]
    P65_ART_02["#327 P65-ART-02"] --> P65_ART_05["#331 P65-ART-05"]
    P65_ART_01["#326 P65-ART-01"] --> P65_GATE_01["#332 P65-GATE-01"]
    P65_ART_02["#327 P65-ART-02"] --> P65_GATE_01["#332 P65-GATE-01"]
    P65_GD_01["#328 P65-GD-01"] --> P65_GATE_01["#332 P65-GATE-01"]
    P65_ART_03["#329 P65-ART-03"] --> P65_GATE_01["#332 P65-GATE-01"]
    P65_ART_04["#330 P65-ART-04"] --> P65_GATE_01["#332 P65-GATE-01"]
    P65_ART_05["#331 P65-ART-05"] --> P65_GATE_01["#332 P65-GATE-01"]
    P65_GATE_01["#332 P65-GATE-01"] --> X_P7_GATE_G2["↗ #126 P7-GATE-G2"]
    P65_GATE_01 --> X_P7_INT_01["↗ #125 P7-INT-01"]
```

## P7 — Canto I Hardening and Release

```mermaid
flowchart TD
    P7_DEC_21["#99 P7-DEC-21"]
    P7_QA_01["#117 P7-QA-01"]
    P7_QA_02["#118 P7-QA-02"]
    P7_QA_03["#119 P7-QA-03"]
    P7_QA_04["#120 P7-QA-04"]
    P7_OPS_01["#121 P7-OPS-01"]
    P7_DEC_05["#122 P7-DEC-05"]
    P7_OPS_02["#123 P7-OPS-02"]
    P7_QA_05["#124 P7-QA-05"]
    P7_INT_01["#125 P7-INT-01"]
    P7_GATE_G2["#126 P7-GATE-G2"]
    QA["#237 QA"]
    QA["#265 QA"]
    P7_QA_06["#306 P7-QA-06"]
    P0_GATE_01["↗ #7 P0-GATE-01"] --> P7_DEC_21
    P6_GATE_01["↗ #116 P6-GATE-01"] --> P7_QA_01
    P6_GATE_01["↗ #116 P6-GATE-01"] --> P7_QA_02
    P6_GATE_01["↗ #116 P6-GATE-01"] --> P7_QA_03
    P6_GATE_01["↗ #116 P6-GATE-01"] --> P7_QA_04
    P5_GATE_01["↗ #98 P5-GATE-01"] --> P7_OPS_01
    P0_GATE_01["↗ #7 P0-GATE-01"] --> P7_DEC_05
    P7_DEC_05["#122 P7-DEC-05"] --> P7_OPS_02
    P6_GATE_01["↗ #116 P6-GATE-01"] --> P7_OPS_02
    P7_DEC_21["#99 P7-DEC-21"] --> P7_OPS_02
    P7_QA_01["#117 P7-QA-01"] --> P7_QA_05
    P7_QA_02["#118 P7-QA-02"] --> P7_QA_05
    P7_QA_03["#119 P7-QA-03"] --> P7_QA_05
    P7_QA_04["#120 P7-QA-04"] --> P7_QA_05
    P7_OPS_01["#121 P7-OPS-01"] --> P7_QA_05
    P7_QA_02 --> P7_INT_01
    P7_QA_03 --> P7_INT_01
    P7_QA_04 --> P7_INT_01
    P65_GATE_01["↗ #332 P65-GATE-01"] --> P7_INT_01
    P7_INT_01["#125 P7-INT-01"] --> P7_GATE_G2
    QA["↗ #265 QA"] --> P7_GATE_G2
    P7_QA_06["#306 P7-QA-06"] --> P7_GATE_G2
    P4_GATE_01["↗ #78 P4-GATE-01"] --> QA
    P6_GATE_01["↗ #116 P6-GATE-01"] --> P7_QA_06
```

## P8 — Live Operations and Next Canto

```mermaid
flowchart TD
    P8_OPS_01["#127 P8-OPS-01"]
    P8_DEC_39["#128 P8-DEC-39"]
    P8_LO_01["#129 P8-LO-01"]
    P8_INT_01["#130 P8-INT-01"]
    P8_DEC_38["#131 P8-DEC-38"]
    P8_LO_02["#132 P8-LO-02"]
    P8_NAR_01["#133 P8-NAR-01"]
    P8_GATE_01["#134 P8-GATE-01"]
    P7_GATE_G2["↗ #126 P7-GATE-G2"] --> P8_OPS_01
    P0_GATE_01["↗ #7 P0-GATE-01"] --> P8_DEC_39
    P7_GATE_G2["↗ #126 P7-GATE-G2"] --> P8_LO_01
    P8_LO_01["#129 P8-LO-01"] --> P8_INT_01
    P8_OPS_01["#127 P8-OPS-01"] --> P8_INT_01
    P8_DEC_39["#128 P8-DEC-39"] --> P8_INT_01
    P7_GATE_G2["↗ #126 P7-GATE-G2"] --> P8_DEC_38
    P8_INT_01["#130 P8-INT-01"] --> P8_LO_02
    P8_DEC_38["#131 P8-DEC-38"] --> P8_LO_02
    P7_GATE_G2["↗ #126 P7-GATE-G2"] --> P8_NAR_01
    P8_INT_01["#130 P8-INT-01"] --> P8_GATE_01
    P8_NAR_01["#133 P8-NAR-01"] --> P8_GATE_01
    P8_OPS_01["#127 P8-OPS-01"] --> P8_GATE_01
```

## P9 — Solana Simulated Integration Module

```mermaid
flowchart TD
    P9_ADR_10["#135 P9-ADR-10"]
    P9_SOL_01["#136 P9-SOL-01"]
    P9_SOL_02["#137 P9-SOL-02"]
    P9_SOL_03["#138 P9-SOL-03"]
    P9_SOL_04["#139 P9-SOL-04"]
    P9_SOL_05["#140 P9-SOL-05"]
    P9_INT_01["#141 P9-INT-01"]
    P9_QA_01["#142 P9-QA-01"]
    P9_DOC_01["#143 P9-DOC-01"]
    P9_GATE_01["#144 P9-GATE-01"]
    P1_ADR_10["↗ #36 P1-ADR-10"] --> P9_ADR_10
    P5_GATE_01["↗ #98 P5-GATE-01"] --> P9_ADR_10
    P9_ADR_10["#135 P9-ADR-10"] --> P9_SOL_01
    P9_SOL_01["#136 P9-SOL-01"] --> P9_SOL_02
    P9_SOL_01["#136 P9-SOL-01"] --> P9_SOL_03
    P9_ADR_10["#135 P9-ADR-10"] --> P9_SOL_04
    P5_GATE_01["↗ #98 P5-GATE-01"] --> P9_SOL_04
    P9_SOL_02["#137 P9-SOL-02"] --> P9_SOL_05
    P9_SOL_01["#136 P9-SOL-01"] --> P9_INT_01
    P9_SOL_02["#137 P9-SOL-02"] --> P9_INT_01
    P9_SOL_05["#140 P9-SOL-05"] --> P9_INT_01
    P9_INT_01["#141 P9-INT-01"] --> P9_QA_01
    P9_SOL_03["#138 P9-SOL-03"] --> P9_QA_01
    P9_SOL_04["#139 P9-SOL-04"] --> P9_QA_01
    P9_QA_01["#142 P9-QA-01"] --> P9_DOC_01
    P9_DOC_01["#143 P9-DOC-01"] --> P9_GATE_01
```

## P14–P16 proposed sequence

The [draft issue index](PHASE_ISSUE_INDEX.md#p14p16--draft-issue-specifications) maps the detailed dependencies. Source inventory and contract design can overlap. P15 wallet integration consumes the accepted P14 backend interface and qualification. P16 can write copy and recruit while P14/P15 proceed. Its final demo and formal case run require both integrated candidates.

```mermaid
flowchart LR
    P13["P13 baseline"] --> A14["P14 asset mobility and settlement"]
    A14 --> Q14["P14 devnet qualification"]
    P13 --> A15["P15 source audit and browser port"]
    Q14 --> W15["P15 wallet integration"]
    A15 --> W15
    W15 --> Q15["P15 browser parity gate"]
    A15 --> Q15
    R16["P16 rules and copy"] --> D16["P16 frozen demo"]
    Q14 --> D16
    Q15 --> D16
    D16 --> QA16["P16 consolidated QA"]
    D16 --> PI16["P16 player evidence"]
    QA16 --> G16["P16 submission gate"]
    PI16 --> G16
```
