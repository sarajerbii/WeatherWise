import {
  AfterViewInit,
  Component,
  ElementRef,
  Input,
  OnChanges,
  OnDestroy,
  SimpleChanges,
  ViewChild,
} from '@angular/core';
import { Chart, ChartConfiguration, registerables } from 'chart.js';

Chart.register(...registerables);

export interface WeatherChartDataset {
  label: string;
  /** null : pas de mesure à cette heure (la courbe relie les points voisins). */
  data: (number | null)[];
  borderColor: string;
  backgroundColor: string;
  fill?: boolean;
  type?: 'line' | 'bar';
}

@Component({
  selector: 'ww-weather-chart',
  standalone: true,
  template: `
    <div class="relative w-full" [style.height.px]="height">
      <canvas #chartCanvas></canvas>
    </div>
  `,
})
export class WeatherChartComponent implements AfterViewInit, OnChanges, OnDestroy {
  @ViewChild('chartCanvas', { static: true }) canvasRef!: ElementRef<HTMLCanvasElement>;

  @Input() labels: string[] = [];
  @Input() datasets: WeatherChartDataset[] = [];
  @Input() chartType: 'line' | 'bar' = 'line';
  @Input() yAxisSuffix = '';
  @Input() height = 260;
  @Input() theme: 'glass' | 'light' = 'glass';

  private chart: Chart | null = null;

  ngAfterViewInit(): void {
    this.renderChart();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if ((changes['labels'] || changes['datasets'] || changes['chartType'] || changes['theme']) && this.chart) {
      this.renderChart();
    }
  }

  ngOnDestroy(): void {
    this.chart?.destroy();
    this.chart = null;
  }

  private renderChart(): void {
    if (!this.canvasRef?.nativeElement) return;
    if (this.chart) {
      this.chart.destroy();
    }

    const isGlass = this.theme === 'glass';
    const tickColor = isGlass ? 'rgba(226, 232, 240, 0.85)' : '#475569';
    const gridColor = isGlass ? 'rgba(186, 230, 253, 0.14)' : 'rgba(56, 189, 248, 0.14)';
    const legendColor = isGlass ? 'rgba(241, 245, 249, 0.92)' : '#334155';

    const config: ChartConfiguration = {
      type: this.chartType,
      data: {
        labels: this.labels,
        datasets: this.datasets.map((ds) => ({
          label: ds.label,
          data: ds.data,
          borderColor: ds.borderColor,
          backgroundColor: ds.backgroundColor,
          fill: ds.fill ?? false,
          spanGaps: true,
          tension: 0.4,
          borderWidth: 2.6,
          pointRadius: 3.5,
          pointHoverRadius: 6,
          pointBackgroundColor: isGlass ? '#0f172a' : '#ffffff',
          pointBorderColor: ds.borderColor,
          pointBorderWidth: 2,
          borderRadius: this.chartType === 'bar' ? 8 : 0,
        })),
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        animation: {
          duration: 550,
          easing: 'easeOutQuart',
        },
        interaction: { mode: 'index', intersect: false },
        plugins: {
          legend: {
            display: this.datasets.length > 1,
            position: 'top',
            labels: {
              usePointStyle: true,
              boxWidth: 8,
              color: legendColor,
              font: { family: 'DM Sans, sans-serif', size: 12, weight: 600 },
            },
          },
          tooltip: {
            backgroundColor: 'rgba(9, 17, 36, 0.94)',
            titleColor: '#7dd3fc',
            bodyColor: '#f8fafc',
            borderColor: 'rgba(125, 211, 252, 0.35)',
            borderWidth: 1,
            padding: 12,
            cornerRadius: 12,
          },
        },
        scales: {
          x: {
            grid: { display: false },
            ticks: { color: tickColor, font: { size: 11 } },
          },
          y: {
            grid: { color: gridColor },
            ticks: {
              color: tickColor,
              font: { family: 'JetBrains Mono, monospace', size: 11 },
              callback: (val) => `${val}${this.yAxisSuffix}`,
            },
          },
        },
      },
    };

    this.chart = new Chart(this.canvasRef.nativeElement, config);
  }
}
