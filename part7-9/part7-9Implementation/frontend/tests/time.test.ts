import {describe,it,expect} from 'vitest';import {wallTime,localInput} from '../src/app/core/time';
describe('Explicit interview time zone conversion',()=>{
 it('round-trips an ordinary UTC instant',()=>{expect(wallTime('2027-01-15T10:00','Europe/Bucharest')).toBe('2027-01-15T08:00:00Z');expect(localInput('2027-01-15T08:00:00Z','Europe/Bucharest')).toBe('2027-01-15T10:00');});
 it('rejects a time skipped by daylight saving even with an occurrence choice',()=>{for(const choice of ['reject','earlier','later'] as const)expect(()=>wallTime('2027-03-28T03:30','Europe/Bucharest',choice)).toThrow();});
 it('requires an explicit choice when the clock repeats',()=>{expect(()=>wallTime('2027-10-31T03:30','Europe/Bucharest')).toThrow();expect(wallTime('2027-10-31T03:30','Europe/Bucharest','earlier')).toBe('2027-10-31T00:30:00Z');expect(wallTime('2027-10-31T03:30','Europe/Bucharest','later')).toBe('2027-10-31T01:30:00Z');});
});
