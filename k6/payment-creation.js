import http from 'k6/http';
import { check } from 'k6';

export const options = {
    vus: 10,
    duration: '30s',
};

export default function () {
    const idempotencyKey =
        `K6-BASELINE-${__VU}-${__ITER}`;

    const payload = JSON.stringify({
        idempotencyKey: idempotencyKey,
        amount: 1500.00,
        currency: 'INR',
    });

    const response = http.post(
        'http://localhost:8080/api/payments',
        payload,
        {
            headers: {
                'Content-Type': 'application/json',
            },
        }
    );

    check(response, {
        'status is 200': (response) => response.status === 200,
        'payment is completed': (response) =>
            response.json('status') === 'COMPLETED',
    });
}