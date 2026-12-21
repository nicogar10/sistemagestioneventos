// Chart.js reutiliza las cifras de la vista. Solo se envían recuentos agregados.
const actividad = document.getElementById('actividad');
const cuentas = document.getElementById('cuentas');
const desglose = document.getElementById('desglose');

if (typeof Chart === 'undefined') {
    // Si la biblioteca no se carga, se puede seguir consultando la lista diaria.
    if (actividad) actividad.parentElement.hidden = true;
    if (cuentas) cuentas.hidden = true;
    desglose.open = true;
} else {
    Chart.defaults.font.family = 'system-ui, sans-serif';
    Chart.defaults.color = '#526680';
    Chart.defaults.animation = false;
    Chart.defaults.plugins.legend.display = false;

    if (actividad) {
        const dias = [...desglose.querySelectorAll('time')].map(t => t.textContent.slice(0, 5));
        const totales = [...desglose.querySelectorAll('strong')].map(t => Number(t.textContent));
        const azul = '#245cce';
        new Chart(actividad, {
            type: 'line',
            data: {
                labels: dias,
                datasets: [{
                    label: 'Operaciones', data: totales,
                    borderColor: azul, backgroundColor: 'rgba(36, 92, 206, .09)',
                    borderWidth: 2.5, fill: true, cubicInterpolationMode: 'monotone',
                    pointRadius: dias.length === 7 ? 4 : 2,
                    pointBackgroundColor: '#fff', pointHoverRadius: 6
                }]
            },
            options: {
                maintainAspectRatio: false,
                interaction: { intersect: false, mode: 'index' },
                scales: {
                    x: {
                        grid: { display: false }, border: { display: false },
                        ticks: { maxRotation: 0, maxTicksLimit: 7 }
                    },
                    y: {
                        beginAtZero: true, suggestedMax: 4, border: { display: false },
                        grid: { color: '#e8eef5' }, ticks: { precision: 0, maxTicksLimit: 6 }
                    }
                }
            }
        });
    }

    if (cuentas) {
        const cantidades = [...document.querySelectorAll('.leyenda strong')].map(t => Number(t.textContent));
        new Chart(cuentas, {
            type: 'doughnut',
            data: {
                labels: ['Activas', 'Desactivadas'],
                datasets: [{
                    data: cantidades, backgroundColor: ['#088470', '#e98269'],
                    borderWidth: cantidades.includes(0) ? 0 : 3
                }]
            },
            options: { cutout: '76%', maintainAspectRatio: false, plugins: { tooltip: { enabled: false } } }
        });
    }
}
