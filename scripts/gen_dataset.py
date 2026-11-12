"""Gera dataset/categorias.json e as ilustrações dos produtos em dataset/images/.

Uso: uv run --with pillow scripts/gen_dataset.py [base_url_das_imagens]
Produtos e fabricantes são fictícios. Toda matriz sugerida sai com RC <= 0,10.
"""

import json
import math
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "dataset"
IMAGES = ROOT / "dataset-images"
BASE = sys.argv[1] if len(sys.argv) > 1 else "https://raw.githubusercontent.com/migpbor/compareai-pdm/main/dataset-images/"
RI = {1: 0, 2: 0, 3: 0.58, 4: 0.90, 5: 1.12, 6: 1.24, 7: 1.32, 8: 1.41, 9: 1.45, 10: 1.49}


def crit(cid, name, typ, unit, desc):
    return {"id": cid, "name": name, "type": typ, "unit": unit, "description": desc}


def prod(pid, name, model, maker, desc, values):
    return {"id": pid, "name": name, "model": model, "manufacturer": maker, "description": desc,
            "imageUrl": BASE + pid + ".png", "values": values}


def full(upper, n):
    m = [[1.0] * n for _ in range(n)]
    k = 0
    for i in range(n):
        for j in range(i + 1, n):
            m[i][j] = upper[k]
            m[j][i] = 1.0 / upper[k]
            k += 1
    return m


def cr(m):
    n = len(m)
    gm = [math.prod(r) ** (1 / n) for r in m]
    w = [g / sum(gm) for g in gm]
    lm = sum(sum(m[i][j] * w[j] for j in range(n)) / w[i] for i in range(n)) / n
    return ((lm - n) / (n - 1)) / RI[n] if RI[n] else 0.0, w


CATEGORIES = [
    {
        "id": "notebooks_corporativos",
        "name": "Notebooks Corporativos",
        "description": "Notebooks para equipes de desenvolvimento de software (TI / Hardware).",
        "icon": "laptop",
        "color": "#3F51B5",
        "criteria": [
            crit("c1", "Desempenho (CPU/RAM)", "BENEFIT", "pontos", "Score em benchmarks de processamento"),
            crit("c2", "Preço de aquisição", "COST", "R$", "Valor total de compra"),
            crit("c3", "Autonomia de bateria", "BENEFIT", "horas", "Uso contínuo longe da tomada"),
            crit("c4", "Peso / portabilidade", "COST", "kg", "Massa total do equipamento"),
            crit("c5", "Qualidade de construção", "BENEFIT", "nota 1-10", "Chassi, tela e teclado"),
        ],
        # c1>c2 2, c1>c3 3, c1>c4 4, c1>c5 3, c2>c3 2, c2>c4 3, c2>c5 2, c3>c4 2, c3=c5, c5>c4 2
        "upper": [2, 3, 4, 3, 2, 3, 2, 2, 1, 1 / 2],
        "products": [
            prod("nb_a", "Notebook A", "Titan W16 Workstation", "Orbis Computing",
                 "Estação de trabalho com foco em altíssimo desempenho de processamento.",
                 {"c1": 9800, "c2": 14500, "c3": 6, "c4": 2.4, "c5": 8}),
            prod("nb_b", "Notebook B", "Aero X14 Ultrabook", "Lumen Devices",
                 "Ultrabook premium com foco em ultraportabilidade e bateria.",
                 {"c1": 7200, "c2": 11800, "c3": 16, "c4": 1.1, "c5": 9}),
            prod("nb_c", "Notebook C", "Vector 15 Plus", "Kora Tech",
                 "Opção de custo-benefício intermediário.",
                 {"c1": 6500, "c2": 6200, "c3": 9, "c4": 1.7, "c5": 6}),
            prod("nb_d", "Notebook D", "Bastion R15 Rugged", "Ferro Systems",
                 "Construção robusta e tela de alta resolução.",
                 {"c1": 7800, "c2": 10400, "c3": 10, "c4": 2.1, "c5": 9}),
        ],
    },
    {
        "id": "smartphones_premium",
        "name": "Smartphones Premium",
        "description": "Smartphones de topo de linha (Tecnologia / Consumo).",
        "icon": "smartphone",
        "color": "#00897B",
        "criteria": [
            crit("c1", "Desempenho (Geekbench)", "BENEFIT", "pontos", "Score multi-core no Geekbench"),
            crit("c2", "Preço de venda", "COST", "R$", "Preço de lançamento"),
            crit("c3", "Qualidade das câmeras", "BENEFIT", "nota 1-10", "Avaliação do conjunto de câmeras"),
            crit("c4", "Autonomia de bateria", "BENEFIT", "mAh", "Capacidade da bateria"),
            crit("c5", "Armazenamento interno", "BENEFIT", "GB", "Memória interna"),
        ],
        # preço e câmera pesam mais
        "upper": [1 / 2, 1, 2, 3, 2, 3, 4, 2, 3, 2],
        "products": [
            prod("sp_a", "Smartphone A", "Nova Ultra 5", "Aster Mobile",
                 "Flagship com o processador mais rápido da linha.",
                 {"c1": 2900, "c2": 8999, "c3": 9, "c4": 4700, "c5": 512}),
            prod("sp_b", "Smartphone B", "Lens Pro 12", "Prisma",
                 "Foco em fotografia, com câmera de 200 MP e zoom óptico.",
                 {"c1": 2400, "c2": 7499, "c3": 10, "c4": 4500, "c5": 256}),
            prod("sp_c", "Smartphone C", "Vita 8", "Quanta Phones",
                 "Custo-benefício com bom equilíbrio geral.",
                 {"c1": 1700, "c2": 2799, "c3": 7, "c4": 5000, "c5": 256}),
            prod("sp_d", "Smartphone D", "Endure Max", "Voltis",
                 "Bateria gigante para dois dias de uso.",
                 {"c1": 1500, "c2": 2299, "c3": 6, "c4": 6500, "c5": 128}),
        ],
    },
    {
        "id": "veiculos_eletricos",
        "name": "Veículos Elétricos",
        "description": "Veículos elétricos e híbridos de entrada (Automobilístico / ESG).",
        "icon": "car",
        "color": "#43A047",
        "criteria": [
            crit("c1", "Autonomia elétrica", "BENEFIT", "km", "Alcance com carga completa"),
            crit("c2", "Preço de aquisição", "COST", "R$", "Preço sugerido"),
            crit("c3", "Tempo de carga rápida", "COST", "min (20-80%)", "Tempo para ir de 20% a 80%"),
            crit("c4", "Seguro anual", "COST", "R$", "Custo médio do seguro por ano"),
            crit("c5", "Pacote de segurança ADAS", "BENEFIT", "nota 1-10", "Assistências à condução"),
        ],
        "upper": [1, 3, 4, 2, 3, 3, 2, 2, 1 / 2, 1 / 3],
        "products": [
            prod("ve_a", "Veículo Elétrico A", "Volt S", "Arco Motors",
                 "Sedã elétrico com bom alcance e acabamento.",
                 {"c1": 420, "c2": 239900, "c3": 32, "c4": 9800, "c5": 8}),
            prod("ve_b", "Veículo Elétrico B", "City E", "Pampa Auto",
                 "Compacto urbano, o mais barato da categoria.",
                 {"c1": 310, "c2": 159900, "c3": 40, "c4": 7200, "c5": 6}),
            prod("ve_c", "Veículo Híbrido C", "Duo H", "Serra Veículos",
                 "Híbrido plug-in: motor a combustão estende a autonomia.",
                 {"c1": 680, "c2": 189900, "c3": 55, "c4": 8100, "c5": 7}),
            prod("ve_d", "Veículo Elétrico D", "Horizon GT", "Nexo Mobility",
                 "SUV elétrico premium com o pacote ADAS mais completo.",
                 {"c1": 520, "c2": 299900, "c3": 25, "c4": 12500, "c5": 9}),
        ],
    },
    {
        "id": "provedores_nuvem",
        "name": "Provedores de Nuvem",
        "description": "Serviços de infraestrutura em nuvem (B2B).",
        "icon": "cloud",
        "color": "#FB8C00",
        "criteria": [
            crit("c1", "Custo da instância padrão", "COST", "USD/hora", "Instância de uso geral, 4 vCPU"),
            crit("c2", "Disponibilidade (SLA)", "BENEFIT", "% uptime", "Disponibilidade garantida em contrato"),
            crit("c3", "Latência média de rede", "COST", "ms", "Latência até São Paulo"),
            crit("c4", "Ecossistema / suporte", "BENEFIT", "nota 1-10", "Serviços gerenciados e suporte"),
            crit("c5", "Desempenho de I/O de disco", "BENEFIT", "IOPS", "IOPS do disco padrão"),
        ],
        "upper": [2, 3, 2, 3, 2, 1, 2, 1 / 2, 1, 2],
        "products": [
            prod("cl_a", "Provedor A", "Nimbus Compute", "Nimbus Cloud",
                 "O maior ecossistema de serviços gerenciados.",
                 {"c1": 0.096, "c2": 99.99, "c3": 18, "c4": 10, "c5": 16000}),
            prod("cl_b", "Provedor B", "Stratus VM", "Stratus",
                 "Forte integração com ferramentas corporativas.",
                 {"c1": 0.090, "c2": 99.95, "c3": 22, "c4": 9, "c5": 12000}),
            prod("cl_c", "Provedor C", "Cirrus Engine", "Cirrus",
                 "Rede global de baixa latência.",
                 {"c1": 0.085, "c2": 99.99, "c3": 15, "c4": 8, "c5": 15000}),
            prod("cl_d", "Provedor D", "Cumulus Bare", "Cumulus",
                 "O menor preço por hora e o disco mais rápido.",
                 {"c1": 0.070, "c2": 99.90, "c3": 28, "c4": 6, "c5": 20000}),
        ],
    },
]


def draw_images():
    from PIL import Image, ImageDraw

    IMAGES.mkdir(exist_ok=True)
    for c in CATEGORIES:
        base = tuple(int(c["color"][k:k + 2], 16) for k in (1, 3, 5))
        for p in c["products"]:
            w, h = 800, 600
            img = Image.new("RGB", (w, h))
            d = ImageDraw.Draw(img)
            for y in range(h):
                t = y / h
                d.line([(0, y), (w, y)], fill=tuple(int(v * (1 - 0.45 * t) + 255 * 0.15 * (1 - t)) for v in base))
            # silhueta simples por categoria
            fg = (255, 255, 255)
            cx, cy = w // 2, h // 2
            icon = c["icon"]
            if icon == "laptop":
                d.rounded_rectangle([cx - 200, cy - 130, cx + 200, cy + 110], 18, outline=fg, width=10)
                d.polygon([(cx - 260, cy + 130), (cx + 260, cy + 130), (cx + 230, cy + 165), (cx - 230, cy + 165)], fill=fg)
            elif icon == "smartphone":
                d.rounded_rectangle([cx - 95, cy - 180, cx + 95, cy + 180], 30, outline=fg, width=10)
                d.ellipse([cx - 12, cy + 140, cx + 12, cy + 164], fill=fg)
            elif icon == "car":
                d.rounded_rectangle([cx - 250, cy - 10, cx + 250, cy + 90], 30, outline=fg, width=10)
                d.polygon([(cx - 150, cy - 10), (cx - 90, cy - 100), (cx + 110, cy - 100), (cx + 170, cy - 10)], outline=fg, width=10)
                for x in (cx - 150, cx + 150):
                    d.ellipse([x - 50, cy + 60, x + 50, cy + 160], fill=base, outline=fg, width=10)
            else:
                for (x, y, r) in [(cx - 90, cy + 20, 90), (cx + 20, cy - 40, 120), (cx + 130, cy + 30, 80)]:
                    d.ellipse([x - r, y - r, x + r, y + r], fill=fg)
                d.rectangle([cx - 180, cy + 30, cx + 210, cy + 110], fill=fg)
            # Sem texto na imagem: o app mostra nome e modelo, e o recorte varia por tela.
            img.save(IMAGES / f"{p['id']}.png", optimize=True)


def main():
    out = {"version": 1, "updatedAt": "2026-11-28", "categories": []}
    for c in CATEGORIES:
        m = full(c["upper"], len(c["criteria"]))
        ratio, w = cr(m)
        assert ratio <= 0.10, f"{c['id']}: RC {ratio:.4f}"
        print(f"{c['id']}: RC={ratio:.4f} pesos={[round(x, 3) for x in w]}")
        cat = {k: v for k, v in c.items() if k != "upper"}
        cat["pairwiseMatrix"] = [[round(v, 10) for v in row] for row in m]
        out["categories"].append(cat)
    OUT.mkdir(exist_ok=True)
    (OUT / "categorias.json").write_text(json.dumps(out, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    if "--no-images" not in sys.argv:
        draw_images()


if __name__ == "__main__":
    main()
