# Código para Graficas.ipynb (Prácticas 2-7)

---

## Práctica 2 – Smart Surveillance
```python
import matplotlib.pyplot as plt
import numpy as np

politicas = ['Informada', 'Ingenua']
tiempo_ejecucion = [4, 4]
energia_total = [3130566.41, 3130566.41]
cpu_promedio = [0.00, 0.00]
ram_promedio = [0.94, 0.94]
red_total = [0.00, 0.00]
costo_cloud = [0.00, 0.00]

fig, axs = plt.subplots(2, 3, figsize=(15, 10))
axs = axs.flatten()
metricas = [
    ('Tiempo de Ejecución (s)', tiempo_ejecucion),
    ('Consumo Total de Energía (W)', energia_total),
    ('CPU Promedio (%)', cpu_promedio),
    ('RAM Promedio (%)', ram_promedio),
    ('Uso Total de Red (MB)', red_total),
    ('Costo Cloud ($)', costo_cloud)
]
for i, (titulo, valores) in enumerate(metricas):
    bars = axs[i].bar(politicas, valores, color=['#1f77b4', '#ff7f0e'])
    axs[i].set_title(titulo)
    axs[i].set_ylabel('Valor')
    for bar in bars:
        yval = bar.get_height()
        axs[i].text(bar.get_x() + bar.get_width()/2, yval + 0.02 * max(valores), f'{yval:.2f}', ha='center', va='bottom')
    axs[i].grid(axis='y', linestyle='--', alpha=0.7)
plt.tight_layout()
plt.savefig('ImagenesGraficas/Practica2/grafica_practica2_comparativa.png', dpi=300)
plt.show()
```

---

## Práctica 3 – eHealth System
```python
import matplotlib.pyplot as plt
estrategias = ['Centralized', 'Distributed']
tiempo_ejecucion = [187, 164]
energia_total = [3053495.60, 5677405.16]
ram_promedio = [0.86, None]
red_total = [56.61, 0.00]
costo_cloud = [81872.00, 63910.00]

fig, axs = plt.subplots(1, 3, figsize=(18, 6))
axs[0].bar(estrategias, energia_total, color=['#1f77b4', '#ff7f0e'])
axs[0].set_title('Consumo Total de Energía (W)')
axs[0].set_ylabel('Energía (W)')
for i, v in enumerate(energia_total):
    axs[0].text(i, v + 0.02 * max(energia_total), f'{v:.2f}', ha='center')
axs[0].grid(axis='y', linestyle='--', alpha=0.7)

axs[1].bar(estrategias, [tiempo_ejecucion[0], tiempo_ejecucion[1]], color=['#1f77b4', '#ff7f0e'])
axs[1].set_title('Tiempo de Ejecución (s)')
axs[1].set_ylabel('Tiempo (s)')
for i, v in enumerate(tiempo_ejecucion):
    axs[1].text(i, v + 0.02 * max(tiempo_ejecucion), f'{v:.2f}', ha='center')
axs[1].grid(axis='y', linestyle='--', alpha=0.7)

axs[2].bar(estrategias, costo_cloud, color=['#1f77b4', '#ff7f0e'])
axs[2].set_title('Costo Cloud ($)')
axs[2].set_ylabel('Costo ($)')
for i, v in enumerate(costo_cloud):
    axs[2].text(i, v + 0.02 * max(costo_cloud), f'{v:.2f}', ha='center')
axs[2].grid(axis='y', linestyle='--', alpha=0.7)
plt.tight_layout()
plt.savefig('ImagenesGraficas/Practica3/grafica_practica3_comparativa.png', dpi=300)
plt.show()
```

---

## Práctica 4 – Smart Agriculture
```python
import matplotlib.pyplot as plt
modos = ['Energy Saving', 'Performance']
tiempo_ejecucion = [260, 157]
energia_total = [923914.86, 988170.29]
ram_promedio = [0.20, 0.20]
red_total = [277.52, 370.03]
costo_cloud = [0.00, 0.00]

fig, axs = plt.subplots(1, 2, figsize=(12, 6))
axs[0].bar(modos, energia_total, color=['#1f77b4', '#ff7f0e'])
axs[0].set_title('Consumo Total de Energía (W)')
axs[0].set_ylabel('Energía (W)')
for i, v in enumerate(energia_total):
    axs[0].text(i, v + 0.02 * max(energia_total), f'{v:.2f}', ha='center')
axs[0].grid(axis='y', linestyle='--', alpha=0.7)

axs[1].bar(modos, tiempo_ejecucion, color=['#1f77b4', '#ff7f0e'])
axs[1].set_title('Tiempo de Ejecución (s)')
axs[1].set_ylabel('Tiempo (s)')
for i, v in enumerate(tiempo_ejecucion):
    axs[1].text(i, v + 0.02 * max(tiempo_ejecucion), f'{v:.2f}', ha='center')
axs[1].grid(axis='y', linestyle='--', alpha=0.7)
plt.tight_layout()
plt.savefig('ImagenesGraficas/Practica4/grafica_practica4_comparativa.png', dpi=300)
plt.show()
```

---

## Práctica 5 – Vehicular Network
```python
import matplotlib.pyplot as plt
configuraciones = ['Con Migración', 'Sin Migración']
tiempo_ejecucion = [227, 105]
costo_cloud = [23453.20, 774177.03]

fig, axs = plt.subplots(1, 2, figsize=(12, 6))
axs[0].bar(configuraciones, tiempo_ejecucion, color=['#1f77b4', '#ff7f0e'])
axs[0].set_title('Tiempo de Ejecución (s)')
axs[0].set_ylabel('Tiempo (s)')
for i, v in enumerate(tiempo_ejecucion):
    axs[0].text(i, v + 0.02 * max(tiempo_ejecucion), f'{v:.2f}', ha='center')
axs[0].grid(axis='y', linestyle='--', alpha=0.7)

axs[1].bar(configuraciones, costo_cloud, color=['#1f77b4', '#ff7f0e'])
axs[1].set_title('Costo Cloud ($)')
axs[1].set_ylabel('Costo ($)')
for i, v in enumerate(costo_cloud):
    axs[1].text(i, v + 0.02 * max(costo_cloud), f'{v:.2f}', ha='center')
axs[1].grid(axis='y', linestyle='--', alpha=0.7)
plt.tight_layout()
plt.savefig('ImagenesGraficas/Practica5/grafica_practica5_comparativa.png', dpi=300)
plt.show()
```

---

## Práctica 6 – Smart City
```python
import matplotlib.pyplot as plt
configuracion = ['Ciudad Inteligente']
tiempo_ejecucion = [208]
energia_total = [4695462.67]
ram_promedio = [0.83]
red_total = [24.95]
costo_cloud = [58654.20]

fig, axs = plt.subplots(1, 2, figsize=(12, 6))
axs[0].bar(configuracion, energia_total, color=['#1f77b4'])
axs[0].set_title('Consumo Total de Energía (W)')
axs[0].set_ylabel('Energía (W)')
axs[0].text(0, energia_total[0] + 0.02 * energia_total[0], f'{energia_total[0]:.2f}', ha='center')
axs[0].grid(axis='y', linestyle='--', alpha=0.7)

axs[1].bar(configuracion, tiempo_ejecucion, color=['#1f77b4'])
axs[1].set_title('Tiempo de Ejecución (s)')
axs[1].set_ylabel('Tiempo (s)')
axs[1].text(0, tiempo_ejecucion[0] + 0.02 * tiempo_ejecucion[0], f'{tiempo_ejecucion[0]:.2f}', ha='center')
axs[1].grid(axis='y', linestyle='--', alpha=0.7)
plt.tight_layout()
plt.savefig('ImagenesGraficas/Practica6/grafica_practica6_comparativa.png', dpi=300)
plt.show()
```

---

## Práctica 7 – Industria 4.0
```python
import matplotlib.pyplot as plt
escenarios = ['Escenario 1', 'Escenario 2']
tiempo_ejecucion = [16, 15]
energia_total = [11866393.91, 11866393.91]
costo_cloud = [30720.00, 30720.00]

fig, axs = plt.subplots(1, 2, figsize=(12, 6))
axs[0].bar(escenarios, energia_total, color=['#1f77b4', '#ff7f0e'])
axs[0].set_title('Consumo Total de Energía (W)')
axs[0].set_ylabel('Energía (W)')
for i, v in enumerate(energia_total):
    axs[0].text(i, v + 0.02 * max(energia_total), f'{v:.2f}', ha='center')
axs[0].grid(axis='y', linestyle='--', alpha=0.7)

axs[1].bar(escenarios, tiempo_ejecucion, color=['#1f77b4', '#ff7f0e'])
axs[1].set_title('Tiempo de Ejecución (s)')
axs[1].set_ylabel('Tiempo (s)')
for i, v in enumerate(tiempo_ejecucion):
    axs[1].text(i, v + 0.02 * max(tiempo_ejecucion), f'{v:.2f}', ha='center')
axs[1].grid(axis='y', linestyle='--', alpha=0.7)
plt.tight_layout()
plt.savefig('ImagenesGraficas/Practica7/grafica_practica7_comparativa.png', dpi=300)
plt.show()
```

---